package com.fic.resource_management.knowledge;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/knowledge/wiki")
public class KnowledgeWikiController {

    private final KnowledgeWikiService wiki;
    private final KnowledgeWikiChat chat;
    private final KnowledgeWorkspaceService workspaces;

    @GetMapping("/pages")
    public KnowledgeWikiService.Overview pages(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) UUID workspaceId,
            @RequestParam(defaultValue = "1") @Min(1) @Max(1000000) int page,
            @RequestParam(defaultValue = "") @Size(max = 200) String query,
            @RequestParam(required = false) UUID source) {
        return wiki.pages(scope(jwt, workspaceId).baseId(), page, query, source == null ? "" : source.toString());
    }

    @GetMapping("/article")
    public KnowledgeWikiService.Article article(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) UUID workspaceId,
            @RequestParam String slug) {
        return wiki.article(scope(jwt, workspaceId).baseId(), slug);
    }

    @PostMapping("/enable")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void enable(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) UUID workspaceId) {
        wiki.enable(scope(jwt, workspaceId).baseId());
    }

    @GetMapping("/builds")
    public KnowledgeWikiService.BuildPage builds(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) UUID workspaceId,
            @RequestParam(defaultValue = "1") @Min(1) @Max(1000000) int page) {
        return wiki.builds(scope(jwt, workspaceId).baseId(), page);
    }

    @PostMapping("/builds/{document}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void build(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) UUID workspaceId,
            @PathVariable UUID document,
            @RequestParam(defaultValue = "false") boolean retry) {
        wiki.build(scope(jwt, workspaceId).baseId(), document, retry);
    }

    @GetMapping("/sources/{document}")
    public KnowledgeWikiService.SourcePreview source(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) UUID workspaceId,
            @PathVariable UUID document,
            @RequestParam(required = false) UUID chunk, @RequestParam(defaultValue = "1") @Min(1) @Max(1000000) int page) {
        return wiki.source(scope(jwt, workspaceId).baseId(), document, chunk, page);
    }

    @PostMapping("/conversations")
    @ResponseStatus(HttpStatus.CREATED)
    public KnowledgeWikiChat.Conversation create(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) UUID workspaceId) {
        var scope = scope(jwt, workspaceId);
        return chat.create(scope.externalUser(), scope.baseId());
    }

    @GetMapping("/conversations/{session}")
    public ResponseEntity<List<KnowledgeWikiChat.Message>> history(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) UUID workspaceId,
            @PathVariable UUID session) {
        var scope = scope(jwt, workspaceId);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(chat.history(scope.externalUser(), scope.baseId(), session.toString()));
    }

    @PostMapping(value = "/conversations/{session}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<StreamingResponseBody> ask(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) UUID workspaceId,
            @PathVariable UUID session,
            @Valid @RequestBody Question question) {
        var scope = scope(jwt, workspaceId);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).header("X-Accel-Buffering", "no")
                .body(chat.ask(scope.externalUser(), scope.baseId(), session.toString(), question.query(), question.slug()));
    }

    @PostMapping("/conversations/{session}/stop")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void stop(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) UUID workspaceId,
            @PathVariable UUID session, @Valid @RequestBody Stop request) {
        chat.stop(scope(jwt, workspaceId).externalUser(), session.toString(), request.messageId().toString());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail handleWikiError(ResponseStatusException exception) {
        return exception.getBody();
    }

    private KnowledgeWorkspaceService.Scope scope(Jwt jwt, UUID workspaceId) {
        return workspaces.resolve(jwt.getSubject(), workspaceId);
    }

    public record Question(@NotBlank @Size(max = 4000) String query, @Size(max = 500) String slug) { }
    public record Stop(@NotNull UUID messageId) { }
}
