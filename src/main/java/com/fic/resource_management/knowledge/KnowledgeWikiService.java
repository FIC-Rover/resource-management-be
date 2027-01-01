package com.fic.resource_management.knowledge;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
class KnowledgeWikiService {

    private static final int PAGE_SIZE = 20;
    private final WeKnoraClient client;

    static boolean enabled(JsonNode base) {
        return base != null && base.path("indexing_strategy").path("wiki_enabled").asBoolean(false);
    }

    static boolean autoGenerates(JsonNode base) {
        return enabled(base) && base.path("wiki_config").path("auto_generate").asBoolean(true);
    }

    Overview pages(String id, int page, String query, String source) {
        JsonNode base = client.findBase(id);
        if (!enabled(base)) return new Overview(base != null, false, false, false, List.of(), false);
        JsonNode pages = client.wikiPages(id, page, query.strip(), source);
        JsonNode stats = client.wikiStats(id);
        boolean building = stats.path("is_active").asBoolean() || stats.path("pending_tasks").asLong() > 0;
        if (!building) {
            building = client.list(id, 1).path("data").valueStream().anyMatch(file ->
                    List.of("pending", "processing", "finalizing").contains(file.path("parse_status").asString("")));
        }
        return new Overview(true, true, autoGenerates(base), building, pages.path("pages").valueStream()
                .map(KnowledgeWikiService::articleSummary).toList(), page < pages.path("total_pages").asInt());
    }

    Article article(String id, String slug) {
        if (slug.length() > 500 || !slug.matches("[a-z0-9_-]+(?:/[a-z0-9_-]+)*")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Wiki page.");
        }
        JsonNode result = client.wikiPage(id, slug);
        if (!id.equals(result.path("knowledge_base_id").asString()) || !"published".equals(result.path("status").asString())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Wiki page not found.");
        }
        var sources = result.path("source_refs").valueStream().map(ref -> ref.asString().split("\\|", 2))
                .filter(parts -> !parts[0].isBlank())
                .map(parts -> new Source(parts[0].strip(), parts.length > 1 ? parts[1].strip() : "")).toList();
        var notes = result.path("contributions").valueStream()
                .map(note -> new Note(note.path("title").asString(""), note.path("content").asString(""))).toList();
        return new Article(articleSummary(result), result.path("content").asString(""), sources, notes,
                result.path("in_links").valueStream().map(JsonNode::asString)
                        .map(link -> new Link(link, result.path("in_link_titles").path(link).asString(""))).toList());
    }

    void enable(String id) {
        JsonNode base = client.findBase(id);
        if (base == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Upload a source document first.");
        if (!autoGenerates(base)) client.enableWiki(id, base);
    }

    BuildPage builds(String id, int page) {
        if (!enabled(client.findBase(id))) return new BuildPage(List.of(), false);
        return listBuilds(id, page);
    }

    private BuildPage listBuilds(String id, int page) {
        JsonNode result = client.wikiDocuments(id, page);
        var documents = result.path("documents").valueStream().map(doc -> new Build(
                doc.path("knowledge_id").asString(), doc.path("title").asString(), doc.path("parse_status").asString(),
                doc.path("wiki_status").asString(), doc.path("pages_done").asInt(), doc.path("pages_total").asInt())).toList();
        return new BuildPage(documents, (long) page * PAGE_SIZE < result.path("total").asLong());
    }

    void build(String id, UUID document, boolean retry) {
        sourceDocument(id, document.toString());
        if (!autoGenerates(client.findBase(id))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Enable automatic Wiki generation before generating pages.");
        }
        if (retry) client.retryWiki(id, document.toString());
        else client.reparse(id, document.toString());
    }

    SourcePreview source(String id, UUID document, UUID chunk, int page) {
        JsonNode file = sourceDocument(id, document.toString());
        String title = file.path("title").asString(file.path("file_name").asString(""));
        if (chunk != null) {
            JsonNode result = client.get("/api/v1/chunks/by-id/{id}", chunk).path("data");
            if (!document.toString().equals(result.path("knowledge_id").asString())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Source excerpt not found.");
            }
            return new SourcePreview(title, List.of(result.path("content").asString()), false);
        }
        JsonNode result = client.get("/api/v1/chunks/{id}?page={page}&page_size=20", document, page);
        return new SourcePreview(title, result.path("data").valueStream().map(node -> node.path("content").asString()).toList(),
                (long) page * PAGE_SIZE < result.path("total").asLong());
    }

    private JsonNode sourceDocument(String id, String document) {
        JsonNode file = client.get("/api/v1/knowledge/{id}", document).path("data");
        if (!id.equals(file.path("knowledge_base_id").asString())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Source document not found.");
        }
        return file;
    }

    private static Summary articleSummary(JsonNode page) {
        return new Summary(page.path("slug").asString(""), page.path("title").asString(""),
                page.path("summary").asString(""), page.path("page_type").asString(""),
                page.path("category_path").valueStream().map(JsonNode::asString).toList());
    }

    record Overview(boolean hasLibrary, boolean enabled, boolean autoGenerate, boolean building, List<Summary> pages,
                    boolean hasNextPage) { }
    record Summary(String slug, String title, String summary, String type, List<String> category) { }
    record Article(Summary page, String content, List<Source> sources, List<Note> notes, List<Link> related) { }
    record Note(String title, String content) { }
    record Source(String id, String title) { }
    record Link(String slug, String title) { }
    record Build(String id, String title, String parseStatus, String status, int pagesDone, int pagesTotal) { }
    record BuildPage(List<Build> documents, boolean hasNextPage) { }
    record SourcePreview(String title, List<String> excerpts, boolean hasNextPage) { }
}
