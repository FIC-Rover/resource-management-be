package com.fic.resource_management.knowledge;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
class KnowledgeWikiChat {

    private static final Set<String> READ_TOOLS = Set.of("wiki_search", "wiki_read_page", "read_document");
    private final WeKnoraClient client;
    private final KnowledgeWikiService wiki;
    private final JsonMapper json;
    private final String agentId;

    KnowledgeWikiChat(WeKnoraClient client, KnowledgeWikiService wiki, JsonMapper json,
                      @Value("${app.weknora.wiki-agent-id}") String agentId) {
        this.client = client;
        this.wiki = wiki;
        this.json = json;
        this.agentId = agentId.strip();
    }

    Conversation create(String user, String id) {
        verifyAgent(user);
        if (!KnowledgeWikiService.enabled(client.findBase(id))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Enable Wiki before asking questions.");
        }
        JsonNode session = client.chatPost(user, "/api/v1/sessions", Map.of("title", "ComHub Wiki"));
        if (!ownedBy(session, user)) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Enable direct external-user identity in the WeKnora workspace for Wiki chat.");
        }
        return new Conversation(session.path("id").asString());
    }

    List<Message> history(String user, String id, String session) {
        requireOwner(user, session);
        return client.chatGet(user, "/api/v1/messages/{id}/load?limit=30&resource_urls=handle", session)
                .valueStream().filter(message -> Set.of("user", "assistant").contains(message.path("role").asString()))
                .map(message -> new Message(message.path("id").asString(), message.path("role").asString(),
                        message.path("content").asString(""), references(message, id))).toList();
    }

    void stop(String user, String session, String message) {
        requireOwner(user, session);
        client.chatPost(user, "/api/v1/sessions/{id}/stop", Map.of("message_id", message), session);
    }

    StreamingResponseBody ask(String user, String id, String session, String query, String slug) {
        requireOwner(user, session);
        verifyAgent(user);
        var body = new HashMap<String, Object>(Map.of("query", query.strip(), "agent_id", agentId,
                "agent_enabled", true, "knowledge_base_ids", List.of(id), "web_search_enabled", false, "channel", "api"));
        if (slug != null && !slug.isBlank()) {
            wiki.article(id, slug);
            body.put("page_context", Map.of("knowledge_base_id", id, "wiki_slug", slug));
        }
        return output -> {
            try {
                client.streamChat(user, session, body, (request, response) -> {
                    if (response.getStatusCode().isError()) {
                        emit(output, "error", Map.of("message", response.getStatusCode().value() == 409
                                ? "A reply is still running. Wait for it or start a new conversation."
                                : "WeKnora could not start the reply. Check the Wiki agent and its model."));
                        return null;
                    }
                    try (var reader = new BufferedReader(new InputStreamReader(response.getBody(), StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            if (line.startsWith("data:") && event(output, json.readTree(line.substring(5)), id)) return null;
                        }
                    }
                    emit(output, "error", Map.of("message", "The reply was interrupted."));
                    return null;
                });
            } catch (RuntimeException exception) {
                emit(output, "error", Map.of("message", "The reply was interrupted."));
            }
        };
    }

    private boolean event(OutputStream output, JsonNode event, String id) throws IOException {
        String type = event.path("response_type").asString("");
        switch (type) {
            case "agent_query" -> emit(output, "start", Map.of("messageId", event.path("assistant_message_id").asString("")));
            case "answer" -> emit(output, "answer", Map.of("text", event.path("content").asString("")));
            case "references" -> emit(output, "references", references(event, id));
            case "complete" -> emit(output, "complete", Map.of());
            case "error" -> emit(output, "error", Map.of("message", "WeKnora could not answer this question."));
            default -> { }
        }
        return "complete".equals(type) || "error".equals(type);
    }

    private void emit(OutputStream output, String event, Object payload) throws IOException {
        output.write(("event: " + event + "\ndata: " + json.writeValueAsString(payload) + "\n\n").getBytes(StandardCharsets.UTF_8));
        output.flush();
    }

    private void verifyAgent(String user) {
        if (agentId.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Set WEKNORA_WIKI_AGENT_ID to the read-only Wiki agent.");
        }
        JsonNode config = client.chatGet(user, "/api/v1/agents/{id}", agentId).path("config");
        var tools = config.path("allowed_tools").valueStream().map(JsonNode::asString).toList();
        if (!tools.containsAll(READ_TOOLS) || !READ_TOOLS.containsAll(tools)
                || !"smart-reasoning".equals(config.path("agent_mode").asString(""))
                || !"wiki-qa".equals(config.path("agent_type").asString(""))
                || !"read_only".equals(config.path("access_level").asString(""))
                || !"none".equals(config.path("kb_selection_mode").asString(""))
                || !"none".equals(config.path("mcp_selection_mode").asString(""))
                || !"none".equals(config.path("skills_selection_mode").asString(""))
                || config.path("memory_enabled").asBoolean(true)
                || config.path("web_search_enabled").asBoolean()
                || !config.path("sandbox_config_id").asString("").isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Configure the WeKnora Wiki agent for read-only Wiki Q&A.");
        }
    }

    private void requireOwner(String user, String session) {
        if (!ownedBy(client.chatGet(user, "/api/v1/sessions/{id}", session), user)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found.");
        }
    }

    private static boolean ownedBy(JsonNode session, String user) {
        long tenant = session.path("tenant_id").asLong();
        return tenant > 0 && ("api_external_user:" + tenant + ":" + user).equals(session.path("user_id").asString(""));
    }

    private static List<Reference> references(JsonNode message, String id) {
        return message.path("knowledge_references").valueStream()
                .filter(ref -> id.equals(ref.path("knowledge_base_id").asString("")))
                .map(ref -> new Reference(ref.path("knowledge_id").asString(""), ref.path("id").asString(""),
                        ref.path("knowledge_title").asString(""), ref.path("content").asString(""))).toList();
    }

    record Conversation(String id) { }
    record Message(String id, String role, String content, List<Reference> references) { }
    record Reference(String documentId, String chunkId, String title, String excerpt) { }
}
