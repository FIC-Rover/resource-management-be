package com.fic.resource_management.omniroute;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fic.resource_management.common.client.HttpClientFactory;
import com.fic.resource_management.common.exception.AppException;
import com.fic.resource_management.omniroute.model.OmniRouteModelResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Component
public class OmniRouteClient {

    private final RestClient client;

    public OmniRouteClient(@Value("${omniroute.base-url}") String baseUrl, @Value("${omniroute.management-token}") String managementToken) {
        if (managementToken.isBlank()) {
            throw new IllegalStateException("OMNIROUTE_MANAGEMENT_TOKEN is required.");
        }
        client = HttpClientFactory.builder(baseUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + managementToken.strip()).build();
    }

    public CreatedKey createKey(String name, List<String> allowedModels, Instant expiresAt) {
        CreatedKey key = client.post().uri("/api/keys").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("name", name, "modelAccessMode", "restricted", "allowedModels", allowedModels,
                        "allowedCombos", List.of(), "scopes", List.of(), "noLog", true, "expiresAt", expiresAt))
                .retrieve().body(CreatedKey.class);
        if (key == null || key.id() == null || key.id().isBlank() || key.key() == null || key.key().isBlank()) {
            throw AppException.badGateway("OmniRoute returned an invalid API key.");
        }
        return key;
    }

    public List<OmniRouteModelResponse> listModels() {
        ModelList response = client.get().uri("/api/models").retrieve().body(ModelList.class);
        if (response == null || response.models() == null) {
            throw AppException.badGateway("OmniRoute returned an invalid model list.");
        }
        return response.models();
    }

    public void deleteKey(String keyId) {
        client.delete().uri("/api/keys/{id}", keyId).retrieve()
                .onStatus(status -> status.value() == 404, (request, response) -> {
                })
                .toBodilessEntity();
    }

    public void updateKey(String keyId, String name, List<String> allowedModels, Instant expiresAt) {
        client.patch().uri("/api/keys/{id}", keyId).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("name", name, "modelAccessMode", "restricted", "allowedModels", allowedModels,
                        "expiresAt", expiresAt))
                .retrieve().toBodilessEntity();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ModelList(List<OmniRouteModelResponse> models) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CreatedKey(String id, String key) {
        @Override
        public String toString() {
            return "CreatedKey[id=" + id + ", key=[REDACTED]]";
        }
    }
}
