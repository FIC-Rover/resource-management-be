package com.fic.resource_management.omniroute;

import com.fic.resource_management.omniroute.model.OmniRouteKeyRequest;
import com.fic.resource_management.omniroute.model.OmniRouteKeyResponse;
import com.fic.resource_management.omniroute.model.OmniRouteModelResponse;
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
        String ownerSub = jwt.getSubject();
        String name = jwt.getClaimAsString("name");
        return service.createKey(ownerSub, name != null && !name.isBlank() ? name : ownerSub, request);
    }

    @GetMapping("/me/keys")
    public List<OmniRouteKeyResponse> listKeys(@AuthenticationPrincipal Jwt jwt, @RequestParam int page, @RequestParam int size) {
        return service.listKeys(jwt.getSubject(), page, size);
    }

    @PutMapping("/me/keys/{keyId}")
    public OmniRouteKeyResponse updateKey(@AuthenticationPrincipal Jwt jwt, @PathVariable long keyId, @Valid @RequestBody OmniRouteKeyRequest request) {
        return service.updateKey(jwt.getSubject(), keyId, request);
    }

    @DeleteMapping("/me/keys/{keyId}")
    public void deleteKey(@AuthenticationPrincipal Jwt jwt, @PathVariable long keyId) {
        service.deleteKey(jwt.getSubject(), keyId);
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
