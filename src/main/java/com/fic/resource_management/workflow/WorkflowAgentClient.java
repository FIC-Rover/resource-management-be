package com.fic.resource_management.workflow;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fic.resource_management.common.client.HttpClientFactory;
import com.fic.resource_management.common.exception.AppException;
import com.fic.resource_management.integration.model.IntegrationConnectionResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class WorkflowAgentClient {

    private static final String UNKNOWN_RESULT = "Could not confirm workflow creation. Check n8n before retrying.";

    private final RestClient client;

    public WorkflowAgentClient(@Value("${WORKFLOW_AGENT_URL:}") String baseUrl, @Value("${WORKFLOW_AGENT_KEY:}") String apiKey) {
        client = baseUrl.isBlank() || apiKey.isBlank() ? null
                : HttpClientFactory.builder(baseUrl.strip(), Duration.ofSeconds(90))
                .defaultHeader("X-Workflow-Agent-Key", apiKey.strip()).build();
    }

    Plan plan(String message, Map<String, IntegrationConnectionResponse> accounts) {
        if (client == null) {
            throw AppException.badGateway("Workflow agent is not configured.");
        }
        var catalog = accounts.entrySet().stream()
                .map(entry -> Account.from(entry.getKey(), entry.getValue())).toList();
        Plan plan = client.post().uri("/internal/workflows/plan")
                .body(Map.of("message", message.strip(), "accounts", catalog))
                .retrieve().body(Plan.class);
        if (plan == null || plan.answer() == null) {
            throw AppException.badGateway("Workflow agent returned an invalid plan.");
        }
        return plan;
    }

    Publication publish(Map<String, Object> draft, String token) {
        Publication result;
        try {
            result = client.post().uri("/internal/workflows/publish")
                    .header("X-Workflow-Token", token).body(draft)
                    .retrieve().body(Publication.class);
        } catch (RestClientException exception) {
            throw AppException.badGateway(UNKNOWN_RESULT);
        }
        if (result == null || result.answer() == null || result.answer().isBlank()) {
            throw AppException.badGateway(UNKNOWN_RESULT);
        }
        return result;
    }

    private record Account(String alias, String provider, String integrationId, String accountHint) {
        private static Account from(String alias, IntegrationConnectionResponse connection) {
            String id = connection.getConnectionId();
            return new Account(alias, connection.getProvider(), connection.getIntegrationId(),
                    id.substring(Math.max(0, id.length() - 8)));
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Operation(String account, String method, String path) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Plan(String answer, Map<String, Object> draft, List<Operation> operations) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Publication(String answer, String workflowId, boolean uncertain) {
    }
}
