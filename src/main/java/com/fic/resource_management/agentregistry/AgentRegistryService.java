package com.fic.resource_management.agentregistry;

import com.fic.resource_management.agentregistry.model.AgentRegistryApplyRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class AgentRegistryService {

    private static final Map<String, String> KINDS = Map.of(
            "agents", "Agent", "mcpservers", "MCPServer", "skills", "Skill", "prompts", "Prompt");
    private static final List<String> AGENT_REFERENCE_LISTS = List.of("mcpServers", "plugins", "skills");
    private static final Pattern NAME = Pattern.compile("[a-z0-9]([-a-z0-9]{0,61}[a-z0-9])?(\\.[a-z0-9]([-a-z0-9]{0,61}[a-z0-9])?)*");
    private static final Pattern TAG = Pattern.compile("[A-Za-z0-9_][A-Za-z0-9_.-]{0,127}");

    private final AgentRegistryClient client;

    public JsonNode list(String userId, String kind, int limit, String cursor) {
        resourceKind(kind);
        return client.list(namespace(userId), kind, limit, cursor);
    }

    public JsonNode get(String userId, String kind, String name, String tag) {
        resourceKind(kind);
        validateIdentity(name, tag);
        return client.get(namespace(userId), kind, name, tag);
    }

    public JsonNode apply(String userId, String kind, AgentRegistryApplyRequest request) {
        String resourceKind = resourceKind(kind);
        validateIdentity(request.name(), request.tag());
        String namespace = namespace(userId);
        if ("Agent".equals(resourceKind)) {
            validateAgentReferences(namespace, request.spec());
        }
        return client.apply(namespace, resourceKind, request);
    }

    public void delete(String userId, String kind, String name, String tag) {
        resourceKind(kind);
        validateIdentity(name, tag);
        client.delete(namespace(userId), kind, name, tag);
    }

    private String namespace(String userId) {
        if (userId != null) {
            try {
                UUID id = UUID.fromString(userId);
                if (id.toString().equalsIgnoreCase(userId)) {
                    return "user-" + id;
                }
            } catch (IllegalArgumentException ex) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "A valid Supabase user ID is required.");
            }
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "A valid Supabase user ID is required.");
    }

    private void validateAgentReferences(String namespace, Map<String, Object> spec) {
        // Registry accepts explicit namespaces for Agent references. Keep resolution scoped to the caller.
        spec.forEach((field, value) -> {
            if ("instructions".equalsIgnoreCase(field)) {
                validateReferenceNamespace(namespace, value);
            } else if (value instanceof List<?> refs && AGENT_REFERENCE_LISTS.stream().anyMatch(field::equalsIgnoreCase)) {
                refs.forEach(ref -> validateReferenceNamespace(namespace, ref));
            }
        });
    }

    private void validateReferenceNamespace(String namespace, Object value) {
        if (value instanceof Map<?, ?> ref) {
            ref.forEach((key, target) -> {
                if (key instanceof String field && "namespace".equalsIgnoreCase(field)
                        && target != null && !"".equals(target) && !namespace.equals(target)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Agent references must be in your registry namespace.");
                }
            });
        }
    }

    private String resourceKind(String kind) {
        String resourceKind = KINDS.get(kind);
        if (resourceKind == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown Agent Registry resource kind.");
        }
        return resourceKind;
    }

    private void validateIdentity(String name, String tag) {
        if (name.length() > 253 || !NAME.matcher(name).matches() || !TAG.matcher(tag).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Agent Registry resource name or tag.");
        }
    }
}
