package com.fic.resource_management.drive;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

@Component
class DriveClient {
    private static final String FILES = "/drive/v3/files";
    private static final String ITEM = FILES + "/{id}";
    private static final String FIELDS = "id,name,mimeType,size,modifiedTime,webViewLink,owners(displayName),"
            + "capabilities(canAddChildren,canRename,canTrash,canModifyContent,canDownload)";
    private static final String PDF = "application/pdf";
    private static final int PREVIEW_BYTES = 10 * 1024 * 1024;
    private static final Map<String, String> EXPORT_TYPES = Map.of(
            "application/vnd.google-apps.document", PDF, "application/vnd.google-apps.spreadsheet", PDF,
            "application/vnd.google-apps.presentation", PDF, "application/vnd.google-apps.drawing", PDF);

    private final RestClient client;

    private final ObjectMapper mapper;

    DriveClient(ObjectMapper mapper) {
        this.mapper = mapper;
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(90));
        client = RestClient.builder().baseUrl("https://www.googleapis.com").requestFactory(factory).build();
    }

    JsonNode list(String token, String folderId, String name, String mimeType, String cursor) {
        String query = "trashed = false and '" + escape(folderId) + "' in parents";
        if (name != null && !name.isBlank()) query += " and name contains '" + escape(name.trim()) + "'";
        if (mimeType != null && !mimeType.isBlank()) query += " and mimeType = '" + escape(mimeType) + "'";
        String filter = query;
        return call(() -> client.get().uri(builder -> {
            builder.path(FILES).queryParam("q", "{q}").queryParam("pageSize", 50)
                    .queryParam("orderBy", "folder,name_natural").queryParam("spaces", "drive")
                    .queryParam("fields", "nextPageToken,files(" + FIELDS + ")");
            if (cursor == null || cursor.isBlank()) return builder.build(filter);
            return builder.queryParam("pageToken", "{cursor}").build(filter, cursor);
        }).headers(headers -> headers.setBearerAuth(token)).retrieve().requiredBody(JsonNode.class));
    }

    JsonNode get(String token, String id) {
        return call(() -> client.get().uri(ITEM + "?fields={fields}&supportsAllDrives=true", id, FIELDS)
                .headers(headers -> headers.setBearerAuth(token)).retrieve().requiredBody(JsonNode.class));
    }

    JsonNode save(String token, String id, Map<String, ?> metadata, MultipartFile file) {
        HttpMethod method = id == null ? HttpMethod.POST : HttpMethod.PATCH;
        String path = id == null ? FILES : ITEM;
        Map<String, String> variables = id == null ? Map.of("fields", FIELDS) : Map.of("fields", FIELDS, "id", id);
        String params = "?fields={fields}&supportsAllDrives=true";
        if (file == null) {
            return call(() -> client.method(method).uri(path + params, variables)
                    .headers(headers -> headers.setBearerAuth(token)).contentType(MediaType.APPLICATION_JSON)
                    .body(metadata).retrieve().requiredBody(JsonNode.class));
        }
        MediaType mediaType = file.getContentType() == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(file.getContentType());
        if (file.getSize() <= 5 * 1024 * 1024) {
            String boundary = UUID.randomUUID().toString();
            byte[] head = ("--" + boundary + "\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n"
                    + mapper.writeValueAsString(metadata) + "\r\n--" + boundary + "\r\nContent-Type: " + mediaType + "\r\n\r\n")
                    .getBytes(StandardCharsets.UTF_8);
            byte[] tail = ("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8);
            return call(() -> client.method(method).uri("/upload" + path + params + "&uploadType=multipart", variables)
                    .headers(headers -> headers.setBearerAuth(token))
                    .contentType(new MediaType("multipart", "related", Map.of("boundary", boundary)))
                    .contentLength(head.length + file.getSize() + tail.length)
                    .body(output -> {
                        output.write(head);
                        try (var input = file.getInputStream()) {
                            input.transferTo(output);
                        }
                        output.write(tail);
                    }).retrieve().requiredBody(JsonNode.class));
        }
        URI location = call(() -> client.method(method)
                .uri("/upload" + path + params + "&uploadType=resumable", variables)
                .headers(headers -> headers.setBearerAuth(token)).contentType(MediaType.APPLICATION_JSON)
                .header("X-Upload-Content-Type", mediaType.toString()).header("X-Upload-Content-Length", Long.toString(file.getSize()))
                .body(metadata).retrieve().toBodilessEntity().getHeaders().getLocation());
        if (location == null || !"https".equals(location.getScheme()) || !"www.googleapis.com".equals(location.getHost())
                || location.getPort() != -1 || location.getUserInfo() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Google Drive did not start the upload.");
        }
        return call(() -> client.put().uri(location).headers(headers -> headers.setBearerAuth(token))
                .contentType(mediaType).contentLength(file.getSize())
                .body(output -> {
                    try (var input = file.getInputStream()) {
                        input.transferTo(output);
                    }
                }).retrieve().requiredBody(JsonNode.class));
    }

    Preview preview(String token, String id) {
        JsonNode file = get(token, id);
        String mimeType = file.path("mimeType").asString("");
        String export = EXPORT_TYPES.get(mimeType);
        String type = export == null ? mimeType : export;
        if (!type.matches("application/pdf|image/(png|jpeg|gif|webp|avif)|text/plain")) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Open this file in Google Drive to view it.");
        }
        if (export == null && file.path("size").asLong(0) > PREVIEW_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Open this large file in Google Drive.");
        }
        String path = export == null ? ITEM + "?alt=media&supportsAllDrives=true" : ITEM + "/export?mimeType={mimeType}";
        return call(() -> client.get().uri(path, id, type).headers(headers -> headers.setBearerAuth(token))
                .exchange((request, response) -> {
                    if (response.getStatusCode().isError()) throw driveError(response.getStatusCode().value());
                    byte[] bytes = response.getBody().readNBytes(PREVIEW_BYTES + 1);
                    if (bytes.length > PREVIEW_BYTES) {
                        throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Open this large file in Google Drive.");
                    }
                    return new Preview(type, bytes);
                }));
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("'", "\\'");
    }

    private <T> T call(Supplier<T> request) {
        try {
            return request.get();
        } catch (RestClientResponseException exception) {
            throw driveError(exception.getStatusCode().value());
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Google Drive is unavailable.");
        }
    }

    private ResponseStatusException driveError(int status) {
        return switch (status) {
            case 400 -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Google Drive rejected the request.");
            case 401 -> DriveAuthorization.consentRequired();
            case 403 -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Google Drive denied this operation.");
            case 404 -> new ResponseStatusException(HttpStatus.NOT_FOUND, "File or folder not found in Google Drive.");
            case 429 -> new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Google Drive is busy. Try again shortly.");
            default -> new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Google Drive is unavailable.");
        };
    }

    record Preview(String mimeType, byte[] bytes) {
    }
}
