package com.fic.resource_management.sandbox;

import com.fic.resource_management.sandbox.model.SandboxResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/sandboxes")
public class SandboxController {

    private final SandboxService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SandboxResponse create(@AuthenticationPrincipal Jwt jwt) {
        return service.create(jwt.getSubject());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail handleSandboxError(ResponseStatusException exception) {
        return exception.getBody();
    }
}
