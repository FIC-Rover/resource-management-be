package com.fic.resource_management.department;

import com.fic.resource_management.common.exception.AppException;
import com.fic.resource_management.department.mapper.DepartmentMapper;
import com.fic.resource_management.department.model.Department;
import com.fic.resource_management.department.model.DepartmentRequest;
import com.fic.resource_management.department.model.DepartmentResponse;
import com.fic.resource_management.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class DepartmentService {

    private final DepartmentRepository repository;
    private final DepartmentMapper mapper;
    private final UserRepository userRepository;

    public List<DepartmentResponse> findAll(int page, int size) {
        return repository.findAll(PageRequest.of(page, size, Sort.by("id")))
                .map(mapper::toResponse)
                .getContent();
    }

    public DepartmentResponse get(long id) {
        Department department = repository.findById(id).orElseThrow(() -> AppException.notFound("Department not found."));
        return mapper.toResponse(department);
    }

    @Transactional
    public DepartmentResponse create(DepartmentRequest request) {
        String name = request.getName().strip();

        if (repository.existsByNameIgnoreCase(name)) {
            throw AppException.conflict("Department name already exists.");
        }

        Department department = repository.save(Department.builder().name(name).build());
        return mapper.toResponse(department);
    }

    @Transactional
    public DepartmentResponse update(long id, DepartmentRequest request) {
        Department department = repository.findById(id).orElseThrow(() -> AppException.notFound("Department not found."));
        String name = request.getName().strip();

        if (repository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw AppException.conflict("Department name already exists.");
        }

        department.setName(name);
        return mapper.toResponse(department);
    }

    @Transactional
    public void delete(long id) {
        Department department = repository.findById(id).orElseThrow(() -> AppException.notFound("Department not found."));

        if (userRepository.existsByDepartmentId(id)) {
            throw AppException.conflict("Department still has users.");
        }

        repository.delete(department);
    }
}
