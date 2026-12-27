package com.fic.resource_management.drive;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
class DriveService {
    private static final String FOLDER = "application/vnd.google-apps.folder";

    private final DriveAuthorization authorization;
    private final DriveClient client;

    void connect(Jwt jwt, String refreshToken) {
        authorization.connect(jwt, refreshToken);
    }

    JsonNode list(Jwt jwt, String folderId, String name, String mimeType, String cursor) {
        return client.list(authorization.accessToken(jwt), folderId, name, mimeType, cursor);
    }

    JsonNode create(Jwt jwt, String folderId, String name, boolean folder, MultipartFile file) {
        if (folder == (file != null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a file to upload or create a folder.");
        }
        var metadata = new HashMap<String, Object>();
        metadata.put("name", name.trim());
        metadata.put("parents", List.of(folderId));
        if (folder) metadata.put("mimeType", FOLDER);
        return client.save(authorization.accessToken(jwt), null, metadata, file);
    }

    JsonNode update(Jwt jwt, String id, String name, MultipartFile file) {
        String token = authorization.accessToken(jwt);
        JsonNode entry = client.get(token, id);
        var metadata = new HashMap<String, Object>();
        if (name != null && !name.isBlank() && !name.trim().equals(entry.path("name").asString(""))) {
            metadata.put("name", name.trim());
        }
        if (file != null && entry.path("mimeType").asString("").startsWith("application/vnd.google-apps.")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Edit this file in its Google Workspace editor.");
        }
        return metadata.isEmpty() && file == null ? entry : client.save(token, id, metadata, file);
    }

    void trash(Jwt jwt, String id) {
        client.save(authorization.accessToken(jwt), id, Map.of("trashed", true), null);
    }

    DriveClient.Preview preview(Jwt jwt, String id) {
        return client.preview(authorization.accessToken(jwt), id);
    }
}
