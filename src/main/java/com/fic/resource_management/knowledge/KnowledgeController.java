package com.fic.resource_management.knowledge;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/knowledge")
public class KnowledgeController {

    private final KnowledgeService service;
    private final KnowledgeWorkspaceService workspaces;

    @GetMapping("/workspaces")
    public ResponseEntity<List<KnowledgeWorkspaceService.Workspace>> workspaces(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(workspaces.list(jwt.getSubject()));
    }

    @PostMapping("/workspaces")
    @ResponseStatus(HttpStatus.CREATED)
    public KnowledgeWorkspaceService.Workspace createWorkspace(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateWorkspace request) {
        return workspaces.create(jwt.getSubject(), request.name());
    }

    @GetMapping("/files")
    public ResponseEntity<KnowledgeService.Page> list(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) UUID workspaceId,
            @RequestParam(defaultValue = "1") @Min(1) int page) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.list(workspaces.resolve(jwt.getSubject(), workspaceId), page));
    }

    @PostMapping(value = "/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public KnowledgeService.Document upload(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) UUID workspaceId,
            @RequestParam MultipartFile file) {
        return service.upload(jwt, workspaces.forUpload(jwt.getSubject(), workspaceId), file);
    }

    @PostMapping("/name")
    public KnowledgeService.Name syncName(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) UUID workspaceId) {
        return service.syncName(jwt, workspaces.resolve(jwt.getSubject(), workspaceId));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail handleKnowledgeError(ResponseStatusException exception) {
        return exception.getBody();
    }

    public record CreateWorkspace(@NotBlank @Size(max = 80) String name) { }
}
