package com.fic.resource_management.department;

import com.fic.resource_management.department.mapper.DepartmentMapper;
import com.fic.resource_management.department.model.Department;
import com.fic.resource_management.department.model.DepartmentRequest;
import com.fic.resource_management.department.model.DepartmentResponse;
import com.fic.resource_management.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
        return mapper.toResponse(findEntity(id));
    }

    @Transactional
    public DepartmentResponse create(DepartmentRequest request) {
        String name = request.getName().strip();

        if (repository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Department name already exists.");
        }

        Department department = repository.save(Department.builder().name(name).build());
        return mapper.toResponse(department);
    }

    @Transactional
    public DepartmentResponse update(long id, DepartmentRequest request) {
        Department department = findEntity(id);
        String name = request.getName().strip();

        if (repository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Department name already exists.");
        }

        department.setName(name);
        return mapper.toResponse(department);
    }

    @Transactional
    public void delete(long id) {
        Department department = findEntity(id);

        if (userRepository.existsByDepartment_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Department still has users.");
        }

        repository.delete(department);
    }

    private Department findEntity(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found."));
    }
}
