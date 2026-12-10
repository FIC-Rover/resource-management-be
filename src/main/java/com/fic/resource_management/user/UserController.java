package com.fic.resource_management.user;

import com.fic.resource_management.project.model.ProjectResponse;
import com.fic.resource_management.user.model.UserCreateRequest;
import com.fic.resource_management.user.model.UserResponse;
import com.fic.resource_management.user.model.UserUpdateRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService service;

    @GetMapping
    public List<UserResponse> list(
            @RequestParam(required = false) @Positive Long departmentId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return service.findAll(departmentId, page, size);
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable long id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<UserResponse> create(@Valid @RequestBody UserCreateRequest request) {
        UserResponse response = service.create(request);

        return ResponseEntity.created(URI.create("/api/users/" + response.getId()))
                .body(response);
    }

    @PutMapping("/{id}")
    public UserResponse update(
            @PathVariable long id,
            @Valid @RequestBody UserUpdateRequest request
    ) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        service.delete(id);
    }

    @GetMapping("/{id}/projects")
    public List<ProjectResponse> projects(
            @PathVariable long id,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return service.findProjects(id, page, size);
    }
}
