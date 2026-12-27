package com.fic.resource_management.agentregistry;

import com.fic.resource_management.agentregistry.model.AgentRegistryApplyRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.function.Supplier;

@Component
public class AgentRegistryClient {

    private static final MediaType YAML = MediaType.parseMediaType("application/yaml");
    private static final String ITEM_PATH = "/v0/{kind}/{name}/{tag}?namespace={namespace}";

    private final RestClient client;
    private final ObjectMapper mapper;
    private final String url;

    AgentRegistryClient(@Value("${app.agent-registry.url}") String url, ObjectMapper mapper) {
        this.url = url;
        this.mapper = mapper;
        var httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    JsonNode list(String namespace, String kind, int limit, String cursor) {
        String path = "/v0/{kind}?namespace={namespace}&limit={limit}";
        var request = cursor == null || cursor.isBlank()
                ? client.get().uri(path, kind, namespace, limit)
                : client.get().uri(path + "&cursor={cursor}", kind, namespace, limit, cursor);
        return call(() -> request.retrieve().requiredBody(JsonNode.class));
    }

    JsonNode get(String namespace, String kind, String name, String tag) {
        JsonNode response = call(() -> client.get().uri(ITEM_PATH, kind, name, tag, namespace)
                .retrieve().requiredBody(JsonNode.class));
        if (!"tags".equals(tag) || !response.path("items").isArray()) {
            return response;
        }
        // The upstream list-tags route also matches a tag literally named "tags".
        for (JsonNode item : response.path("items")) {
            if (tag.equals(item.path("metadata").path("tag").asString(""))) {
                return item;
            }
        }
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Agent Registry resource not found.");
    }

    JsonNode apply(String namespace, String kind, AgentRegistryApplyRequest request) {
        var resource = Map.of("apiVersion", "ar.dev/v1alpha1", "kind", kind,
                "metadata", Map.of("namespace", namespace, "name", request.name(), "tag", request.tag()),
                "spec", request.spec());
        // Agent Registry accepts a single JSON document in its YAML request body.
        byte[] body = mapper.writeValueAsBytes(resource);
        JsonNode response = call(() -> client.post().uri("/v0/apply?namespace={namespace}", namespace).contentType(YAML)
                .body(body).retrieve().requiredBody(JsonNode.class));
        JsonNode results = response.path("results");
        if (!results.isArray() || results.size() != 1) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Agent Registry did not return an apply result.");
        }
        JsonNode result = results.path(0);
        return switch (result.path("status").asString("")) {
            case "created", "configured", "unchanged", "staged" -> result;
            case "failed" -> throw applyFailure(result.path("error").asString(""));
            default -> throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Agent Registry returned an unknown apply status.");
        };
    }

    void delete(String namespace, String kind, String name, String tag) {
        call(() -> client.delete().uri(ITEM_PATH, kind, name, tag, namespace).retrieve().toBodilessEntity());
    }

    private ResponseStatusException applyFailure(String error) {
        if (error.startsWith("validation:")) {
            return new ResponseStatusException(HttpStatusCode.valueOf(422), error);
        }
        if (error.startsWith("refs:") || error.startsWith("registries:")) {
            return new ResponseStatusException(HttpStatusCode.valueOf(422), "Agent Registry could not validate a resource reference or source.");
        }
        if (error.startsWith("object ") && error.contains(" is terminating;")) {
            return new ResponseStatusException(HttpStatus.CONFLICT, "Agent Registry resource deletion is in progress.");
        }
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Agent Registry could not apply the resource.");
    }

    private <T> T call(Supplier<T> request) {
        if (url.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Agent Registry is not configured.");
        }
        try {
            return request.get();
        } catch (RestClientResponseException ex) {
            throw switch (ex.getStatusCode().value()) {
                case 400 -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Agent Registry rejected the request parameters.");
                case 404 -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agent Registry resource not found.");
                case 409 -> new ResponseStatusException(HttpStatus.CONFLICT, "Agent Registry reported a resource conflict.");
                default -> new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Agent Registry request failed.");
            };
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Agent Registry request failed.");
        }
    }
}
