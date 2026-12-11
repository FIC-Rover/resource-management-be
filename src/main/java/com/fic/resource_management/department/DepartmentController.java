package com.fic.resource_management.department;

import com.fic.resource_management.department.model.DepartmentRequest;
import com.fic.resource_management.department.model.DepartmentResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/departments")
public class DepartmentController {

    private final DepartmentService service;

    @GetMapping
    public List<DepartmentResponse> list(@RequestParam int page, @RequestParam int size) {
        return service.findAll(page, size);
    }

    @GetMapping("/{id}")
    public DepartmentResponse get(@PathVariable long id) {
        return service.get(id);
    }

    @PostMapping
    public DepartmentResponse create(@Valid @RequestBody DepartmentRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public DepartmentResponse update(@PathVariable long id, @Valid @RequestBody DepartmentRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable long id) {
        service.delete(id);
    }
}
