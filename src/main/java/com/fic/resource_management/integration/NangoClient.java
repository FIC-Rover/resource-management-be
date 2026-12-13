package com.fic.resource_management.integration;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fic.resource_management.common.client.HttpClientFactory;
import com.fic.resource_management.common.exception.AppException;
import com.fic.resource_management.integration.model.IntegrationConnectionRequest;
import com.fic.resource_management.integration.model.IntegrationConnectionResponse;
import com.fic.resource_management.integration.model.IntegrationSessionResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class NangoClient {

    private static final String OWNER_TAG = "end_user_id";
    private final RestClient client;
    private final String baseUrl;

    public NangoClient(@Value("${nango.base-url}") String baseUrl, @Value("${nango.api-key}") String apiKey) {
        this.client = baseUrl.isBlank() || apiKey.isBlank() ? null : HttpClientFactory.builder(baseUrl.strip())
                .defaultHeaders(headers -> headers.setBearerAuth(apiKey.strip()))
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {
                    throw AppException.badGateway("Nango request failed.");
                }).build();
        this.baseUrl = baseUrl.strip();
    }

    List<Connection> listConnections(String owner, String connectionId, int page, int size) {
        ConnectionList result = client().get().uri(builder -> {
            builder.path("/connections").queryParam("tags[" + OWNER_TAG + "]", "{owner}")
                    .queryParam("page", page).queryParam("limit", size);
            return connectionId == null ? builder.build(owner)
                    : builder.queryParam("connectionId", "{connectionId}").build(owner, connectionId);
        }).retrieve().body(ConnectionList.class);

        if (result == null || result.connections() == null
                || result.connections().stream().anyMatch(connection -> !connection.belongsTo(owner))) {
            throw AppException.badGateway("Invalid Nango connection list.");
        }
        return result.connections();
    }

    IntegrationSessionResponse createSession(String owner) {
        return createSession("/connect/sessions", Map.of("tags", Map.of(OWNER_TAG, owner)));
    }

    IntegrationSessionResponse reconnect(IntegrationConnectionRequest request) {
        return createSession("/connect/sessions/reconnect",
                Map.of("connection_id", request.getConnectionId(), "integration_id", request.getIntegrationId()));
    }

    void disconnect(IntegrationConnectionRequest request) {
        client().delete().uri(builder -> builder.path("/connections/{id}")
                        .queryParam("provider_config_key", "{integrationId}")
                        .build(request.getConnectionId(), request.getIntegrationId()))
                .retrieve().onStatus(status -> status.value() == 404, (req, response) -> {
                })
                .toBodilessEntity();
    }

    private IntegrationSessionResponse createSession(String path, Map<String, ?> body) {
        SessionEnvelope result = client().post().uri(path).contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().body(SessionEnvelope.class);
        if (result == null || result.data() == null || result.data().connectLink() == null
                || result.data().token() == null || result.data().token().isBlank()) {
            throw AppException.badGateway("Invalid Nango connect link.");
        }
        URI link = result.data().connectLink();
        if (link.getHost() == null || link.getUserInfo() != null
                || !("http".equalsIgnoreCase(link.getScheme()) || "https".equalsIgnoreCase(link.getScheme()))) {
            throw AppException.badGateway("Invalid Nango connect link.");
        }
        URI connectUrl = UriComponentsBuilder.fromUri(link).replacePath("/").replaceQuery(null).fragment(null)
                .queryParam("apiURL", UriUtils.encodeQueryParam(baseUrl, StandardCharsets.UTF_8))
                .build(true).toUri();
        return new IntegrationSessionResponse(result.data().token(), connectUrl);
    }

    public String proxyBasePath(String provider) {
        var response = client().get().uri("/providers/{provider}", provider)
                .retrieve().body(ProviderResponse.class);
        if (response == null || response.data() == null || response.data().proxy() == null
                || response.data().proxy().baseUrl() == null) {
            throw AppException.badGateway("Nango provider has no configured proxy.");
        }
        String base = response.data().proxy().baseUrl().split("\\s*\\|\\|\\s*", 2)[0];
        if (!base.startsWith("https://") && !base.startsWith("http://")) {
            throw AppException.badGateway("Nango provider has an unsupported proxy base URL.");
        }
        int start = base.indexOf('/', base.indexOf("://") + 3);
        return start < 0 ? "" : base.substring(start).replaceFirst("/+$", "");
    }

    public Object proxy(IntegrationConnectionResponse connection, HttpMethod method, String path,
                        Map<String, String> pathParams, Map<String, Object> query, Object body) {
        var request = client().method(method).uri(builder -> {
                    var values = new LinkedHashMap<String, Object>(pathParams);
                    builder.path("/proxy" + path);
                    for (var entry : query.entrySet()) {
                        var value = entry.getValue();
                        var items = value instanceof List<?> list ? list : java.util.Collections.singletonList(value);
                        for (var item : items) {
                            if (item == null) continue;
                            var key = "__query" + values.size();
                            values.put(key, item);
                            builder.queryParam(entry.getKey(), "{" + key + "}");
                        }
                    }
                    return builder.build(values);
                }).header("Provider-Config-Key", connection.getIntegrationId())
                .header("Connection-Id", connection.getConnectionId());
        if (body != null && method != HttpMethod.GET) {
            request.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        return request.retrieve().body(Object.class);
    }

    private RestClient client() {
        if (client == null) {
            throw AppException.badGateway("Nango is not configured.");
        }
        return client;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ProviderResponse(ProviderData data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ProviderData(ProxyConfig proxy) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ProxyConfig(@JsonProperty("base_url") String baseUrl) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ConnectionList(List<Connection> connections) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Connection(
            @JsonProperty("connection_id") String connectionId,
            @JsonProperty("provider_config_key") String integrationId,
            String provider,
            @JsonProperty("created") Instant createdAt,
            Map<String, String> tags,
            List<ConnectionError> errors
    ) {
        boolean belongsTo(String owner) {
            return tags != null && owner.equals(tags.get(OWNER_TAG));
        }

        IntegrationConnectionResponse toResponse() {
            boolean needsReconnect = errors != null && errors.stream().anyMatch(error -> "auth".equals(error.type()));
            return new IntegrationConnectionResponse(connectionId, integrationId, provider, createdAt, needsReconnect);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ConnectionError(String type) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record SessionEnvelope(SessionData data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record SessionData(String token, @JsonProperty("connect_link") URI connectLink) {
    }
}
