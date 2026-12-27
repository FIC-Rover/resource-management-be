package com.fic.resource_management.omniroute;

import com.fic.resource_management.omniroute.model.OmniRouteIssuedKeyResponse;
import com.fic.resource_management.omniroute.model.OmniRouteKeyRequest;
import com.fic.resource_management.omniroute.model.OmniRouteKeyResponse;
import com.fic.resource_management.omniroute.model.OmniRouteModel;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/omniroute")
public class OmniRouteController {

    private final OmniRouteService service;

    @GetMapping("/catalog")
    public List<OmniRouteModel> catalog(@AuthenticationPrincipal Jwt jwt) {
        return service.catalog(UUID.fromString(jwt.getSubject()));
    }

    @GetMapping("/keys")
    public List<OmniRouteKeyResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return service.listKeys(UUID.fromString(jwt.getSubject()));
    }

    @PostMapping("/keys")
    public ResponseEntity<OmniRouteIssuedKeyResponse> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody OmniRouteKeyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
                .body(service.issueKey(UUID.fromString(jwt.getSubject()), request));
    }

    @PutMapping("/keys/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@AuthenticationPrincipal Jwt jwt, @PathVariable String id, @Valid @RequestBody OmniRouteKeyRequest request) {
        service.updateKey(UUID.fromString(jwt.getSubject()), id, request);
    }

    @DeleteMapping("/keys/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        service.revokeKey(UUID.fromString(jwt.getSubject()), id);
    }
}
