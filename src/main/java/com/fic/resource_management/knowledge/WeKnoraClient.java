package com.fic.resource_management.knowledge;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.function.Supplier;

@Component
class WeKnoraClient {

    private static final String BASES = "/api/v1/knowledge-bases";
    private static final String BASE = BASES + "/{id}";
    private static final String DOCUMENTS = BASE + "/knowledge";

    private final RestClient client;
    private final String apiKey;

    WeKnoraClient(@Value("${app.weknora.url}") String url,
                  @Value("${app.weknora.api-key}") String apiKey) {
        this.apiKey = apiKey;
        var httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        var factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(90));
        client = RestClient.builder().baseUrl(url).requestFactory(factory).defaultHeader("X-API-Key", apiKey).build();
    }

    JsonNode list(String id, int page) {
        return call(() -> client.get().uri(DOCUMENTS + "?page={page}&page_size=20", id, page)
                .retrieve().requiredBody(JsonNode.class));
    }

    JsonNode findBase(String id) {
        try {
            return call(() -> client.get().uri(BASE, id).retrieve().requiredBody(JsonNode.class)).path("data");
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode() == HttpStatus.NOT_FOUND) return null;
            throw exception;
        }
    }

    void create(String id, String name) {
        var body = Map.of("id", id, "name", name, "type", "document",
                "embedding_model_id", defaultEmbeddingModelId());
        JsonNode result = call(() -> client.post().uri(BASES).contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().requiredBody(JsonNode.class));
        if (!id.equals(result.path("data").path("id").asString(""))) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "WeKnora returned an unexpected knowledge base ID.");
        }
    }

    void rename(String id, String name) {
        call(() -> client.patch().uri(BASE, id).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("name", name)).retrieve().toBodilessEntity());
    }

    private String defaultEmbeddingModelId() {
        JsonNode result = call(() -> client.get().uri("/api/v1/models").retrieve()
                .onStatus(status -> status == HttpStatus.FORBIDDEN, (request, response) -> {
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                            "The WeKnora workspace API key needs manage_models to list models.");
                }).requiredBody(JsonNode.class));
        String firstActive = "";
        for (JsonNode model : result.path("data")) {
            if (!"Embedding".equals(model.path("type").asString("")) || !"active".equals(model.path("status").asString(""))) {
                continue;
            }
            String id = model.path("id").asString("");
            if (id.isBlank()) continue;
            // WeKnora overlays the workspace's native-type default onto is_default.
            if (model.path("is_default").asBoolean(false)) return id;
            if (firstActive.isEmpty()) firstActive = id;
        }
        if (firstActive.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Add an active Embedding model in the WeKnora workspace.");
        }
        return firstActive;
    }

    JsonNode upload(String id, MultipartFile file, String filename) {
        var headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.formData().name("file").filename(filename).build());
        var body = new LinkedMultiValueMap<String, Object>();
        body.add("file", new HttpEntity<>(file.getResource(), headers));
        return call(() -> client.post().uri(DOCUMENTS + "/file", id).contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body).retrieve().requiredBody(JsonNode.class));
    }

    private <T> T call(Supplier<T> request) {
        if (apiKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Set WEKNORA_API_KEY in the Resource Management backend .env and restart the backend.");
        }
        try {
            return request.get();
        } catch (RestClientResponseException exception) {
            throw switch (exception.getStatusCode().value()) {
                case 400, 415, 422 -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "WeKnora rejected this request. Check the file format.");
                case 401 -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "WeKnora rejected the workspace API key. Check WEKNORA_API_KEY in the backend .env.");
                case 403 -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "The WeKnora workspace API key needs manage_kbs, ingest and retrieve permissions.");
                case 404 -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Knowledge base not found.");
                case 409 -> new ResponseStatusException(HttpStatus.CONFLICT, "This file already exists in your knowledge base.");
                case 413 -> new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "The file exceeds the WeKnora upload limit.");
                case 429 -> new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "WeKnora is busy. Try again shortly.");
                default -> new ResponseStatusException(HttpStatus.BAD_GATEWAY, "WeKnora could not complete the request.");
            };
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "WeKnora is unavailable.");
        }
    }
}
