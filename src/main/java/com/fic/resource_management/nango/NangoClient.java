package com.fic.resource_management.nango;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@Component
public class NangoClient {

    private static final String USER_TAG = "end_user_id";
    private static final int PAGE_SIZE = 100;

    private final RestClient client;
    private final String apiKey;

    NangoClient(@Value("${app.nango.url}") String url, @Value("${app.nango.api-key}") String apiKey) {
        this.apiKey = apiKey;
        var httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.client = RestClient.builder().baseUrl(url).requestFactory(factory)
                .defaultHeaders(headers -> headers.setBearerAuth(apiKey)).build();
    }

    List<Integration> listIntegrations() {
        return call(() -> client.get().uri("/integrations").retrieve().requiredBody(Integrations.class)).data();
    }

    ConnectSession createConnectSession(String userId, List<String> integrationIds) {
        return call(() -> client.post().uri("/connect/sessions").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("tags", Map.of(USER_TAG, userId), "allowed_integrations", integrationIds))
                .retrieve().requiredBody(ConnectSessionEnvelope.class)).data();
    }

    List<Connection> listConnections(String userId) {
        List<Connection> connections = new ArrayList<>();
        for (int page = 0; ; page++) {
            List<Connection> batch = listConnectionsPage(userId, page);
            connections.addAll(batch);
            if (batch.size() < PAGE_SIZE) {
                return connections;
            }
        }
    }

    private List<Connection> listConnectionsPage(String userId, int page) {
        return call(() -> client.get().uri(uri -> uri.path("/connections")
                        .queryParam("tags[" + USER_TAG + "]", "{userId}")
                        .queryParam("limit", PAGE_SIZE).queryParam("page", page).build(userId))
                .retrieve().requiredBody(Connections.class)).connections();
    }

    private <T> T call(Supplier<T> request) {
        if (apiKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Nango is not configured.");
        }
        try {
            return request.get();
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Nango request failed.");
        }
    }

    private record Integrations(List<Integration> data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Integration(@JsonProperty("unique_key") String uniqueKey,
                              @JsonProperty("display_name") String displayName, String provider,
                              @JsonProperty("missing_fields") List<String> missingFields) {

        boolean needsSetup() {
            return missingFields != null && !missingFields.isEmpty();
        }
    }

    private record ConnectSessionEnvelope(ConnectSession data) {
    }

    private record Connections(List<Connection> connections) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ConnectSession(@JsonProperty("connect_link") String connectLink, @JsonProperty("expires_at") Instant expiresAt) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Connection(@JsonProperty("connection_id") String connectionId, @JsonProperty("provider_config_key") String providerConfigKey, String provider,
                             @JsonProperty("created") Instant createdAt) {
    }
}
