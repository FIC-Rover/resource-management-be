package com.fic.resource_management.omniroute;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fic.resource_management.omniroute.model.OmniRouteModelResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Component
public class OmniRouteClient {

    private final RestClient restClient;

    public OmniRouteClient(
            @Value("${omniroute.base-url}") String baseUrl,
            @Value("${omniroute.management-token}") String managementToken
    ) {
        if (managementToken.isBlank()) {
            throw new IllegalStateException("OMNIROUTE_MANAGEMENT_TOKEN is required.");
        }
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(15));
        restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(factory)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + managementToken.strip())
                .build();
    }

    private static ResponseStatusException upstreamFailure() {
        // Never forward upstream bodies or exception messages: they may contain credentials.
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "OmniRoute request failed. Check connectivity and the management token's admin scope.");
    }

    public CreatedKey createKey(String name, List<String> allowedModels, Instant expiresAt) {
        try {
            CreatedKey key = restClient.post().uri("/api/keys")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "name", name,
                            "modelAccessMode", "restricted",
                            "allowedModels", allowedModels,
                            "allowedCombos", List.of(),
                            "scopes", List.of(),
                            "noLog", true,
                            "expiresAt", expiresAt))
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (request, response) -> {
                        throw upstreamFailure();
                    })
                    .body(CreatedKey.class);
            if (key == null || key.id() == null || key.id().isBlank()
                    || key.key() == null || key.key().isBlank()) {
                throw upstreamFailure();
            }
            return key;
        } catch (RestClientException exception) {
            throw upstreamFailure();
        }
    }

    public List<OmniRouteModelResponse> listModels() {
        try {
            ModelList response = restClient.get().uri("/api/models")
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (request, upstream) -> {
                        throw upstreamFailure();
                    })
                    .body(ModelList.class);
            if (response == null || response.models() == null) {
                throw upstreamFailure();
            }
            return response.models();
        } catch (RestClientException exception) {
            throw upstreamFailure();
        }
    }

    public void deleteKey(String keyId) {
        try {
            restClient.delete().uri("/api/keys/{id}", keyId)
                    .retrieve()
                    .onStatus(status -> status.value() == 404, (request, response) -> {
                    })
                    .onStatus(HttpStatusCode::isError, (request, response) -> {
                        throw upstreamFailure();
                    })
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            throw upstreamFailure();
        }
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
