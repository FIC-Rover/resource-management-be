package com.fic.resource_management.drive;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/drive")
public class DriveController {
    private static final String FILE_ID = "[A-Za-z0-9_-]{1,256}";
    private final DriveService service;

    @PostMapping("/connection")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void connect(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ConnectionRequest request) {
        service.connect(jwt, request.refreshToken());
    }

    @GetMapping("/files")
    public ResponseEntity<JsonNode> list(@AuthenticationPrincipal Jwt jwt,
                                         @RequestParam(defaultValue = "root") @Pattern(regexp = FILE_ID) String folderId,
                                         @RequestParam(required = false) @Size(max = 250) String name,
                                         @RequestParam(required = false) @Size(max = 150) String mimeType,
                                         @RequestParam(required = false) @Size(max = 4096) String cursor) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.list(jwt, folderId, name, mimeType, cursor));
    }

    @PostMapping(value = "/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public JsonNode create(@AuthenticationPrincipal Jwt jwt,
                           @RequestParam(defaultValue = "root") @Pattern(regexp = FILE_ID) String folderId,
                           @RequestParam @NotBlank @Size(max = 250) String name,
                           @RequestParam(defaultValue = "false") boolean folder,
                           @RequestParam(required = false) MultipartFile file) {
        return service.create(jwt, folderId, name, folder, file);
    }

    @PutMapping(value = "/files/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public JsonNode update(@AuthenticationPrincipal Jwt jwt, @PathVariable @Pattern(regexp = FILE_ID) String id,
                           @RequestParam(required = false) @Size(max = 250) String name,
                           @RequestParam(required = false) MultipartFile file) {
        return service.update(jwt, id, name, file);
    }

    @DeleteMapping("/files/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void trash(@AuthenticationPrincipal Jwt jwt, @PathVariable @Pattern(regexp = FILE_ID) String id) {
        service.trash(jwt, id);
    }

    @GetMapping("/files/{id}/preview")
    public ResponseEntity<byte[]> preview(@AuthenticationPrincipal Jwt jwt, @PathVariable @Pattern(regexp = FILE_ID) String id) {
        DriveClient.Preview result = service.preview(jwt, id);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.parseMediaType(result.mimeType()))
                .body(result.bytes());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail handleDriveError(ResponseStatusException exception) {
        return exception.getBody();
    }

    public record ConnectionRequest(@NotBlank @Size(max = 2048) String refreshToken) {
    }
}
