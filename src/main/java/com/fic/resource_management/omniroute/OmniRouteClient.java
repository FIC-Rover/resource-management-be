package com.fic.resource_management.omniroute;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fic.resource_management.omniroute.model.OmniRouteKeyResponse;
import com.fic.resource_management.omniroute.model.OmniRouteModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.function.Supplier;

@Component
public class OmniRouteClient {

    private final RestClient client;
    private final String manageKey;

    OmniRouteClient(@Value("${app.omniroute.url}") String url, @Value("${app.omniroute.manage-key}") String manageKey) {
        this.manageKey = manageKey;
        var httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.client = RestClient.builder().baseUrl(url).requestFactory(factory)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + manageKey).build();
    }

    List<OmniRouteModel> listConnectedModels() {
        return call(() -> client.get().uri("/api/providers").retrieve().requiredBody(ProviderList.class))
                .connections().stream()
                .filter(connection -> Boolean.TRUE.equals(connection.isActive()))
                .map(ProviderConnection::provider)
                .filter(StringUtils::hasText)
                .distinct()
                .flatMap(provider -> call(() -> client.get().uri("/api/v1/providers/{provider}/models", provider)
                        .retrieve().requiredBody(ModelList.class)).data().stream())
                .filter(model -> StringUtils.hasText(model.id()) && StringUtils.hasText(model.ownedBy())
                        && !model.id().contains("*"))
                .distinct()
                .map(model -> new OmniRouteModel(model.ownedBy() + "/" + model.id(), model.ownedBy()))
                .toList();
    }

    List<OmniRouteKeyResponse> listKeys() {
        return call(() -> client.get().uri("/api/keys").retrieve().requiredBody(KeyList.class)).keys().stream()
                .map(key -> new OmniRouteKeyResponse(key.id(), key.name(), key.isActive() && !key.isBanned(),
                        Objects.requireNonNullElse(key.allowedModels(), List.of()), key.expiresAt()))
                .toList();
    }

    CreatedKey createKey(Map<String, Object> policy, Set<String> modelIds) {
        CreatedKey key = call(() -> client.post().uri("/api/keys").contentType(MediaType.APPLICATION_JSON)
                .body(policy).retrieve().requiredBody(CreatedKey.class));
        if (key.id() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "OmniRoute did not return a key ID.");
        }
        try {
            if (key.key() == null || !"restricted".equals(key.modelAccessMode())
                    || !modelIds.equals(key.allowedModels()) || !List.of().equals(key.allowedCombos())) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "OmniRoute did not apply the key policy.");
            }
            updateKey(key.id(), Map.of());
            return key;
        } catch (ResponseStatusException ex) {
            revokeKey(key.id());
            throw ex;
        }
    }

    void updateKey(String id, Map<String, Object> policy) {
        var settings = new HashMap<>(policy);
        settings.put("allowAutoCombos", false);
        settings.put("catalogScope", "models");
        call(() -> client.patch().uri("/api/keys/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .body(settings).retrieve().toBodilessEntity());
    }

    void revokeKey(String id) {
        try {
            call(() -> client.delete().uri("/api/keys/{id}", id).retrieve().toBodilessEntity());
        } catch (ResponseStatusException ex) {
            if (ex.getStatusCode() != HttpStatus.NOT_FOUND) {
                throw ex;
            }
        }
    }

    private <T> T call(Supplier<T> request) {
        if (manageKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "OmniRoute is not configured.");
        }
        try {
            return request.get();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "OmniRoute resource not found.");
        } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "OmniRoute rejected the management credential.");
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "OmniRoute request failed.");
        }
    }

    public record CreatedKey(String id, String key, String modelAccessMode, Set<String> allowedModels, List<String> allowedCombos) {
    }

    private record ProviderList(List<ProviderConnection> connections) {
    }

    private record ProviderConnection(String provider, Boolean isActive) {
    }

    private record ModelList(List<CatalogModel> data) {
    }

    private record CatalogModel(String id, @JsonProperty("owned_by") String ownedBy) {
    }

    private record KeyList(List<ListedKey> keys) {
    }

    private record ListedKey(String id, String name, boolean isActive, boolean isBanned, List<String> allowedModels, Instant expiresAt) {
    }
}
