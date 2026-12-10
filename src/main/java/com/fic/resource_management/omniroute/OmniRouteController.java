package com.fic.resource_management.omniroute;

import com.fic.resource_management.omniroute.model.OmniRouteKeyCreateRequest;
import com.fic.resource_management.omniroute.model.OmniRouteKeyResponse;
import com.fic.resource_management.omniroute.model.OmniRouteModelResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/omniroute")
public class OmniRouteController {

    private final OmniRouteService service;

    @GetMapping("/models")
    @Operation(summary = "List OmniRoute models")
    public List<OmniRouteModelResponse> listModels() {
        return service.listModels();
    }

    @PostMapping("/users/{userId}/keys")
    @Operation(summary = "Create an API key for a user")
    public ResponseEntity<OmniRouteKeyResponse> createKey(
            @PathVariable long userId, @Valid @RequestBody OmniRouteKeyCreateRequest request
    ) {
        OmniRouteKeyResponse response = service.createKey(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore()).body(response);
    }

    @GetMapping("/users/{userId}/keys")
    @Operation(summary = "List a user's API keys")
    public List<OmniRouteKeyResponse> listKeys(
            @PathVariable long userId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return service.listKeys(userId, page, size);
    }

    @DeleteMapping("/users/{userId}/keys/{keyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a user's API key")
    public void deleteKey(@PathVariable long userId, @PathVariable long keyId) {
        service.deleteKey(userId, keyId);
    }
}
