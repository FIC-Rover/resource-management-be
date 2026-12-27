package com.fic.resource_management.knowledge;

import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/knowledge")
public class KnowledgeController {

    private final KnowledgeService service;

    @GetMapping("/files")
    public ResponseEntity<KnowledgeService.Page> list(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "1") @Min(1) int page) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.list(jwt.getSubject(), page));
    }

    @PostMapping(value = "/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public KnowledgeService.Document upload(@AuthenticationPrincipal Jwt jwt, @RequestParam MultipartFile file) {
        return service.upload(jwt, file);
    }

    @PostMapping("/name")
    public KnowledgeService.Name syncName(@AuthenticationPrincipal Jwt jwt) {
        return service.syncName(jwt);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail handleKnowledgeError(ResponseStatusException exception) {
        return exception.getBody();
    }
}
