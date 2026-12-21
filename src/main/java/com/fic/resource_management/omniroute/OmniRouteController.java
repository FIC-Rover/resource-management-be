package com.fic.resource_management.omniroute;

import com.fic.resource_management.omniroute.model.OmniRouteKeyRequest;
import com.fic.resource_management.omniroute.model.OmniRouteKeyResponse;
import com.fic.resource_management.omniroute.model.OmniRouteModelResponse;
import com.fic.resource_management.security.WorkspaceIdentity;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/omniroute")
public class OmniRouteController {

    private final OmniRouteService service;

    @GetMapping("/models")
    public List<OmniRouteModelResponse> listModels() {
        return service.listModels();
    }

    @PostMapping("/me/keys")
    public OmniRouteKeyResponse createKey(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody OmniRouteKeyRequest request, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        String ownerSub = WorkspaceIdentity.ownerId(jwt);
        String name = WorkspaceIdentity.displayName(jwt);
        return service.createKey(ownerSub, name != null && !name.isBlank() ? name : ownerSub, request);
    }

    @GetMapping("/me/keys")
    public List<OmniRouteKeyResponse> listKeys(@AuthenticationPrincipal Jwt jwt, @RequestParam int page, @RequestParam int size) {
        return service.listKeys(WorkspaceIdentity.ownerId(jwt), page, size);
    }

    @PutMapping("/me/keys/{keyId}")
    public OmniRouteKeyResponse updateKey(@AuthenticationPrincipal Jwt jwt, @PathVariable long keyId, @Valid @RequestBody OmniRouteKeyRequest request) {
        return service.updateKey(WorkspaceIdentity.ownerId(jwt), keyId, request);
    }

    @DeleteMapping("/me/keys/{keyId}")
    public void deleteKey(@AuthenticationPrincipal Jwt jwt, @PathVariable long keyId) {
        service.deleteKey(WorkspaceIdentity.ownerId(jwt), keyId);
    }

    @GetMapping("/keys")
    public List<OmniRouteKeyResponse> listAllKeys(@RequestParam int page, @RequestParam int size) {
        return service.listAllKeys(page, size);
    }

    @DeleteMapping("/keys/{keyId}")
    public void deleteAnyKey(@PathVariable long keyId) {
        service.deleteAnyKey(keyId);
    }
}
