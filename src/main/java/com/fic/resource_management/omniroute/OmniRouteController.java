package com.fic.resource_management.omniroute;

import com.fic.resource_management.omniroute.model.OmniRouteKeyCreateRequest;
import com.fic.resource_management.omniroute.model.OmniRouteKeyResponse;
import com.fic.resource_management.omniroute.model.OmniRouteModelResponse;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

    @PostMapping("/users/{userId}/keys")
    public OmniRouteKeyResponse createKey(@PathVariable long userId, @Valid @RequestBody OmniRouteKeyCreateRequest request, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return service.createKey(userId, request);
    }

    @GetMapping("/users/{userId}/keys")
    public List<OmniRouteKeyResponse> listKeys(@PathVariable long userId, @RequestParam int page, @RequestParam int size) {
        return service.listKeys(userId, page, size);
    }

    @DeleteMapping("/users/{userId}/keys/{keyId}")
    public void deleteKey(@PathVariable long userId, @PathVariable long keyId) {
        service.deleteKey(userId, keyId);
    }
}
