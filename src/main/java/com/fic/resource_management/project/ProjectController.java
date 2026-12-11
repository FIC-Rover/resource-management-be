package com.fic.resource_management.project;

import com.fic.resource_management.project.model.ProjectRequest;
import com.fic.resource_management.project.model.ProjectResponse;
import com.fic.resource_management.user.model.UserResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService service;

    @GetMapping
    public List<ProjectResponse> list(@RequestParam int page, @RequestParam int size) {
        return service.findAll(page, size);
    }

    @GetMapping("/{id}")
    public ProjectResponse get(@PathVariable long id) {
        return service.get(id);
    }

    @PostMapping
    public ProjectResponse create(@Valid @RequestBody ProjectRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public ProjectResponse update(@PathVariable long id, @Valid @RequestBody ProjectRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable long id) {
        service.delete(id);
    }

    @GetMapping("/{id}/users")
    public List<UserResponse> members(@PathVariable long id, @RequestParam int page, @RequestParam int size) {
        return service.findMembers(id, page, size);
    }

    @PutMapping("/{id}/users/{userId}")
    public void addMember(@PathVariable long id, @PathVariable long userId) {
        service.addMember(id, userId);
    }

    @DeleteMapping("/{id}/users/{userId}")
    public void removeMember(@PathVariable long id, @PathVariable long userId) {
        service.removeMember(id, userId);
    }
}
