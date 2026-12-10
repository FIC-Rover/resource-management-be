package com.fic.resource_management.user;

import com.fic.resource_management.department.DepartmentRepository;
import com.fic.resource_management.department.model.Department;
import com.fic.resource_management.omniroute.OmniRouteKeyRepository;
import com.fic.resource_management.project.ProjectRepository;
import com.fic.resource_management.project.mapper.ProjectMapper;
import com.fic.resource_management.project.model.ProjectResponse;
import com.fic.resource_management.user.mapper.UserMapper;
import com.fic.resource_management.user.model.User;
import com.fic.resource_management.user.model.UserCreateRequest;
import com.fic.resource_management.user.model.UserResponse;
import com.fic.resource_management.user.model.UserUpdateRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository repository;
    private final UserMapper mapper;
    private final DepartmentRepository departmentRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMapper projectMapper;
    private final OmniRouteKeyRepository omniRouteKeyRepository;

    public List<UserResponse> findAll(Long departmentId, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("id"));
        Page<User> users;

        if (departmentId == null) {
            users = repository.findAll(pageable);
        } else {
            if (!departmentRepository.existsById(departmentId)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found.");
            }

            users = repository.findByDepartment_Id(departmentId, pageable);
        }

        return users.map(mapper::toResponse).getContent();
    }

    public UserResponse get(long id) {
        return mapper.toResponse(findEntity(id));
    }

    @Transactional
    public UserResponse create(UserCreateRequest request) {
        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found."));

        User user = User.builder()
                .fullName(request.getFullName().strip())
                .email(normalizeEmail(request.getEmail()))
                .department(department)
                .build();

        return mapper.toResponse(repository.save(user));
    }

    @Transactional
    public UserResponse update(long id, UserUpdateRequest request) {
        User user = findEntity(id);
        user.setFullName(request.getFullName().strip());
        user.setEmail(normalizeEmail(request.getEmail()));
        return mapper.toResponse(user);
    }

    public List<ProjectResponse> findProjects(long id, int page, int size) {
        findEntity(id);

        return projectRepository.findByMembers_Id(id, PageRequest.of(page, size, Sort.by("id")))
                .map(projectMapper::toResponse)
                .getContent();
    }

    @Transactional
    public void delete(long id) {
        User user = findEntity(id);

        if (omniRouteKeyRepository.existsByUser_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "User still has OmniRoute key records.");
        }

        // Remove join-table entries before deleting the user; projects remain intact.
        projectRepository.findByMembers_Id(id)
                .forEach(project -> project.getMembers().remove(user));

        repository.delete(user);
    }

    private User findEntity(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
    }

    private String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
