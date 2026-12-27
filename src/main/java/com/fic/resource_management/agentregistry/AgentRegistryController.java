package com.fic.resource_management.agentregistry;

import com.fic.resource_management.agentregistry.model.AgentRegistryApplyRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/agent-registry")
public class AgentRegistryController {

    private final AgentRegistryService service;

    @GetMapping("/{kind}")
    public JsonNode list(@AuthenticationPrincipal Jwt jwt, @PathVariable String kind,
                         @RequestParam(defaultValue = "50") @Min(1) @Max(100) int limit,
                         @RequestParam(required = false) String cursor) {
        return service.list(jwt.getSubject(), kind, limit, cursor);
    }

    @GetMapping("/{kind}/{name}/{tag}")
    public JsonNode get(@AuthenticationPrincipal Jwt jwt, @PathVariable String kind,
                        @PathVariable String name, @PathVariable String tag) {
        return service.get(jwt.getSubject(), kind, name, tag);
    }

    @PostMapping("/{kind}")
    public JsonNode apply(@AuthenticationPrincipal Jwt jwt, @PathVariable String kind,
                          @Valid @RequestBody AgentRegistryApplyRequest request) {
        return service.apply(jwt.getSubject(), kind, request);
    }

    @DeleteMapping("/{kind}/{name}/{tag}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable String kind,
                       @PathVariable String name, @PathVariable String tag) {
        service.delete(jwt.getSubject(), kind, name, tag);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail handleRegistryError(ResponseStatusException exception) {
        return exception.getBody();
    }
}
