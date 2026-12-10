package com.fic.resource_management.project;

import com.fic.resource_management.project.model.ProjectRequest;
import com.fic.resource_management.project.model.ProjectResponse;
import com.fic.resource_management.user.model.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService service;

    @GetMapping
    public List<ProjectResponse> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return service.findAll(page, size);
    }

    @GetMapping("/{id}")
    public ProjectResponse get(@PathVariable long id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<ProjectResponse> create(@Valid @RequestBody ProjectRequest request) {
        ProjectResponse response = service.create(request);

        return ResponseEntity.created(URI.create("/api/projects/" + response.getId()))
                .body(response);
    }

    @PutMapping("/{id}")
    public ProjectResponse update(
            @PathVariable long id,
            @Valid @RequestBody ProjectRequest request
    ) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        service.delete(id);
    }

    @GetMapping("/{id}/users")
    public List<UserResponse> members(
            @PathVariable long id,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return service.findMembers(id, page, size);
    }

    @PutMapping("/{id}/users/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Add a user to a project (repeating the request is safe)")
    public void addMember(@PathVariable long id, @PathVariable long userId) {
        service.addMember(id, userId);
    }

    @DeleteMapping("/{id}/users/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a user from a project (repeating the request is safe)")
    public void removeMember(@PathVariable long id, @PathVariable long userId) {
        service.removeMember(id, userId);
    }
}
