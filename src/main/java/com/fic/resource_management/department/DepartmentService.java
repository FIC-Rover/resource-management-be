package com.fic.resource_management.department;

import com.fic.resource_management.department.mapper.DepartmentMapper;
import com.fic.resource_management.department.model.Department;
import com.fic.resource_management.department.model.DepartmentRequest;
import com.fic.resource_management.department.model.DepartmentResponse;
import com.fic.resource_management.user.UserRepository;
import com.fic.resource_management.user.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DepartmentService {

    private final DepartmentRepository repository;
    private final DepartmentMapper mapper;
    private final UserRepository userRepository;

    public List<DepartmentResponse> list() {
        return repository.findAll(Sort.by("id")).stream()
                .map(mapper::toResponse).toList();
    }

    public DepartmentResponse get(Long id) {
        return mapper.toResponse(findDepartment(id));
    }

    @Transactional
    public DepartmentResponse create(DepartmentRequest request) {
        return save(new Department(), request);
    }

    @Transactional
    public DepartmentResponse update(Long id, DepartmentRequest request) {
        return save(findDepartment(id), request);
    }

    @Transactional
    public void delete(Long id) {
        try {
            repository.delete(findDepartment(id));
            repository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Department is still in use.", ex);
        }
    }

    private Department findDepartment(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found."));
    }

    private DepartmentResponse save(Department department, DepartmentRequest request) {
        department.setName(request.getName().strip());
        department.setLeader(findLeader(request.getLeaderId()));
        try {
            return mapper.toResponse(repository.saveAndFlush(department));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Department name is already in use or the leader is no longer available.", ex);
        }
    }

    private User findLeader(UUID id) {
        if (id == null) {
            return null;
        }
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Leader not found."));
    }
}
