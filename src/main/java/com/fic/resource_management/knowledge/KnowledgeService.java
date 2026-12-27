package com.fic.resource_management.knowledge;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
class KnowledgeService {

    private static final String BASE_NAME = "ComHub Personal Knowledge";
    private final WeKnoraClient client;

    private static String knowledgeBaseName(Jwt jwt, String id) {
        String suffix = " · " + id.substring(0, 8);
        if (jwt.getClaims().get("user_metadata") instanceof Map<?, ?> metadata) {
            for (String field : List.of("full_name", "name")) {
                if (metadata.get(field) instanceof String value) {
                    String name = value.replaceAll("\\p{Cc}+", " ").strip();
                    int length = name.codePointCount(0, name.length());
                    if (length > 160) name = name.substring(0, name.offsetByCodePoints(0, 160)).stripTrailing();
                    if (!name.isEmpty()) return BASE_NAME + " · " + name + suffix;
                }
            }
        }
        return BASE_NAME + suffix;
    }

    private static String knowledgeBaseId(String subject) {
        try {
            // This prefix is part of the stored ID. Keep it stable across deployments.
            String name = "comhub:personal-knowledge:" + UUID.fromString(subject);
            return UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)).toString();
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid user identity.");
        }
    }

    private static Document document(JsonNode file) {
        return new Document(file.path("id").asString(""), file.path("file_name").asString(""),
                file.path("title").asString(""), file.path("file_size").asLong(0),
                file.path("parse_status").asString(""), file.path("created_at").asString(""));
    }

    Page list(String subject, int page) {
        String id = knowledgeBaseId(subject);
        JsonNode base = client.findBase(id);
        if (base == null) return new Page(null, List.of(), 0, false, false);
        JsonNode result;
        try {
            result = client.list(id, page);
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode() == HttpStatus.NOT_FOUND) return new Page(null, List.of(), 0, false, false);
            throw exception;
        }
        int pageSize = result.path("page_size").asInt(20);
        var files = new ArrayList<Document>();
        result.path("data").forEach(file -> files.add(document(file)));
        long total = result.path("total").asLong(0);
        String name = base.path("name").asString("");
        return new Page(name, files, total, (long) page * pageSize < total, BASE_NAME.equals(name));
    }

    Document upload(Jwt jwt, MultipartFile file) {
        String id = knowledgeBaseId(jwt.getSubject());
        String originalName = file.getOriginalFilename();
        String filename = originalName == null ? "" : StringUtils.getFilename(originalName.replace('\\', '/'));
        if (file.isEmpty() || !StringUtils.hasText(filename) || filename.chars().anyMatch(Character::isISOControl)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a non-empty file with a valid name.");
        }
        JsonNode base = client.findBase(id);
        if (base == null) {
            try {
                client.create(id, knowledgeBaseName(jwt, id));
            } catch (ResponseStatusException exception) {
                // A concurrent request or a timed-out create may have already created this ID.
                var status = exception.getStatusCode();
                if ((status != HttpStatus.CONFLICT && status != HttpStatus.BAD_GATEWAY) || client.findBase(id) == null) {
                    throw exception;
                }
            }
        } else {
            syncName(jwt, id, base);
        }
        return document(client.upload(id, file, filename).path("data"));
    }

    Name syncName(Jwt jwt) {
        String id = knowledgeBaseId(jwt.getSubject());
        JsonNode base = client.findBase(id);
        return new Name(base == null ? null : syncName(jwt, id, base));
    }

    private String syncName(Jwt jwt, String id, JsonNode base) {
        String name = base.path("name").asString("");
        if (!BASE_NAME.equals(name)) return name;
        String updatedName = knowledgeBaseName(jwt, id);
        client.rename(id, updatedName);
        return updatedName;
    }

    record Page(String name, List<Document> files, long total, boolean hasNextPage, boolean nameNeedsSync) {
    }

    record Name(String name) {
    }

    record Document(String id, String name, String title, long size, String status, String createdAt) {
    }
}
