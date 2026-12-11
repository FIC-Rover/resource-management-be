package com.fic.resource_management.user;

import com.fic.resource_management.project.model.ProjectResponse;
import com.fic.resource_management.user.model.UserCreateRequest;
import com.fic.resource_management.user.model.UserResponse;
import com.fic.resource_management.user.model.UserUpdateRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService service;

    @GetMapping
    public List<UserResponse> list(@RequestParam(required = false) @Positive Long departmentId, @RequestParam int page, @RequestParam int size) {
        return service.findAll(departmentId, page, size);
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable long id) {
        return service.get(id);
    }

    @PostMapping
    public UserResponse create(@Valid @RequestBody UserCreateRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public UserResponse update(@PathVariable long id, @Valid @RequestBody UserUpdateRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable long id) {
        service.delete(id);
    }

    @GetMapping("/{id}/projects")
    public List<ProjectResponse> projects(@PathVariable long id, @RequestParam int page, @RequestParam int size) {
        return service.findProjects(id, page, size);
    }
}
