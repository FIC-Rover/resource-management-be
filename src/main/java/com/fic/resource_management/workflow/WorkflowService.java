package com.fic.resource_management.workflow;

import com.fic.resource_management.common.exception.AppException;
import com.fic.resource_management.integration.IntegrationService;
import com.fic.resource_management.integration.NangoClient;
import com.fic.resource_management.integration.model.IntegrationConnectionRequest;
import com.fic.resource_management.integration.model.IntegrationConnectionResponse;
import com.fic.resource_management.workflow.model.WorkflowChatRequest;
import com.fic.resource_management.workflow.model.WorkflowChatResponse;
import com.fic.resource_management.workflow.model.WorkflowGrant;
import com.fic.resource_management.workflow.model.WorkflowStepRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WorkflowService {

    private static final int MAX_STEPS = 20;
    private static final Set<String> METHODS = Set.of("GET", "POST", "PUT", "PATCH", "DELETE");
    private static final Pattern PATH_VARIABLE = Pattern.compile("\\{([a-zA-Z][a-zA-Z0-9_]*)}");

    private final WorkflowGrantRepository repository;
    private final IntegrationService integrations;
    private final NangoClient nango;
    private final WorkflowAgentClient agent;

    private static void validateParameters(String path, WorkflowStepRequest request) {
        var expected = PATH_VARIABLE.matcher(path).results().map(match -> match.group(1)).collect(Collectors.toSet());
        if (!request.pathParams().keySet().equals(expected)
                || request.pathParams().values().stream().anyMatch(value -> !validPathValue(value))
                || request.query().keySet().stream().anyMatch(name -> !name.matches("[A-Za-z0-9_.$\\[\\]-]{1,80}"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid workflow API parameters.");
        }
    }

    private static boolean validPath(String path) {
        return path != null && path.length() <= 500
                && PATH_VARIABLE.matcher(path).replaceAll("value").matches("(/[A-Za-z0-9._~:@-]+)+")
                && Arrays.stream(path.split("/")).noneMatch(segment -> segment.equals(".") || segment.equals(".."));
    }

    private static boolean validPathValue(String value) {
        return value != null && value.matches("[A-Za-z0-9._~:@+-]{1,255}")
                && !value.equals(".") && !value.equals("..");
    }

    private static ResponseStatusException invalidCredential() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid workflow credential.");
    }

    private static String tokenHash(String token, int step) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest((token + ":" + step).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    public WorkflowChatResponse chat(String owner, WorkflowChatRequest request) {
        var accounts = new LinkedHashMap<String, IntegrationConnectionResponse>();
        for (var connection : request.connections()) {
            accounts.put("account_" + (accounts.size() + 1), integrations.requireConnection(owner, connection));
        }

        var plan = agent.plan(request.message(), accounts);
        if (plan.draft() == null) {
            return new WorkflowChatResponse(plan.answer(), null);
        }

        String token = UUID.randomUUID() + "." + UUID.randomUUID();
        var grants = scopeGrants(owner, token, accounts, plan.operations());
        if (!grants.isEmpty()) {
            repository.saveAll(grants);
        }

        var result = agent.publish(plan.draft(), token);
        if (result.workflowId() == null && !result.uncertain() && !grants.isEmpty()) {
            repository.deleteAll(grants);
        }
        return new WorkflowChatResponse(result.answer(), result.workflowId());
    }

    public Object execute(String token, int step, WorkflowStepRequest request) {
        if (token == null || token.length() != 73 || step < 0 || step >= MAX_STEPS) {
            throw invalidCredential();
        }

        var grant = repository.findById(tokenHash(token, step))
                .filter(candidate -> candidate.getApiPath() != null && candidate.getMethod() != null)
                .orElseThrow(WorkflowService::invalidCredential);
        validateParameters(grant.getApiPath(), request);

        var connection = integrations.requireConnection(grant.getOwner(),
                new IntegrationConnectionRequest(grant.getIntegrationId(), grant.getConnectionId()));
        var result = nango.proxy(connection, HttpMethod.valueOf(grant.getMethod()), grant.getApiPath(),
                request.pathParams(), request.query(), request.body());
        return result == null ? Map.of() : result;
    }

    private List<WorkflowGrant> scopeGrants(String owner, String token, Map<String, IntegrationConnectionResponse> accounts,
                                            List<WorkflowAgentClient.Operation> operations) {
        if (operations == null || operations.size() > MAX_STEPS) {
            throw AppException.badGateway("Workflow agent returned an invalid plan.");
        }

        var grants = new ArrayList<WorkflowGrant>();
        var proxyBases = new HashMap<String, String>();
        for (var operation : operations) {
            var account = operation == null ? null : accounts.get(operation.account());
            if (account == null || operation.method() == null || !METHODS.contains(operation.method()) || !validPath(operation.path())) {
                throw AppException.badGateway("Workflow agent proposed an invalid API step.");
            }

            String base = proxyBases.computeIfAbsent(account.getProvider(), nango::proxyBasePath);
            if (!operation.path().startsWith(base + "/")) {
                throw AppException.badGateway("API path is outside the Nango provider base path.");
            }

            grants.add(WorkflowGrant.builder().tokenHash(tokenHash(token, grants.size())).owner(owner)
                    .integrationId(account.getIntegrationId()).connectionId(account.getConnectionId())
                    .method(operation.method()).apiPath(operation.path().substring(base.length())).build());
        }
        return grants;
    }
}
