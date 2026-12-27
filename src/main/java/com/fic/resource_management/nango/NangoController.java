package com.fic.resource_management.nango;

import com.fic.resource_management.nango.model.NangoConnectSessionResponse;
import com.fic.resource_management.nango.model.NangoConnectionResponse;
import com.fic.resource_management.nango.model.NangoIntegrationResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/nango")
public class NangoController {

    private final NangoService service;

    @GetMapping("/integrations")
    public List<NangoIntegrationResponse> listIntegrations() {
        return service.listIntegrations();
    }

    @PostMapping("/connect-sessions")
    public ResponseEntity<NangoConnectSessionResponse> createConnectSession(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) String integrationId) {
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
                .body(service.createConnectSession(userId(jwt), integrationId));
    }

    @GetMapping("/connections")
    public List<NangoConnectionResponse> listConnections(@AuthenticationPrincipal Jwt jwt) {
        return service.listConnections(userId(jwt));
    }

    private String userId(Jwt jwt) {
        if (!StringUtils.hasText(jwt.getSubject())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "JWT subject is required.");
        }
        return jwt.getSubject();
    }
}
