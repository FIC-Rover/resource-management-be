package com.fic.resource_management.integration;

import com.fic.resource_management.integration.model.IntegrationConnectionRequest;
import com.fic.resource_management.integration.model.IntegrationConnectionResponse;
import com.fic.resource_management.integration.model.IntegrationSessionResponse;
import com.fic.resource_management.security.WorkspaceIdentity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/integrations/me")
public class IntegrationController {

    private final IntegrationService service;

    @GetMapping("/connections")
    public List<IntegrationConnectionResponse> list(@AuthenticationPrincipal Jwt jwt, @RequestParam int page, @RequestParam int size) {
        return service.listConnections(WorkspaceIdentity.ownerId(jwt), page, size);
    }

    @PostMapping("/connect-session")
    public ResponseEntity<IntegrationSessionResponse> connect(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(service.connect(WorkspaceIdentity.ownerId(jwt)));
    }

    @PostMapping("/reconnect-session")
    public ResponseEntity<IntegrationSessionResponse> reconnect(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody IntegrationConnectionRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(service.reconnect(WorkspaceIdentity.ownerId(jwt), request));
    }

    @DeleteMapping("/connections")
    public void disconnect(@AuthenticationPrincipal Jwt jwt, @RequestParam @NotBlank String integrationId, @RequestParam @NotBlank String connectionId) {
        service.disconnect(WorkspaceIdentity.ownerId(jwt), new IntegrationConnectionRequest(integrationId, connectionId));
    }
}
