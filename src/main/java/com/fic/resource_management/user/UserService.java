package com.fic.resource_management.user;

import com.fic.resource_management.department.DepartmentRepository;
import com.fic.resource_management.department.model.Department;
import com.fic.resource_management.user.mapper.UserMapper;
import com.fic.resource_management.user.model.User;
import com.fic.resource_management.user.model.UserRequest;
import com.fic.resource_management.user.model.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository repository;
    private final UserMapper mapper;
    private final DepartmentRepository departmentRepository;

    public List<UserResponse> list() {
        return repository.findAll(Sort.by("id")).stream()
                .map(mapper::toResponse).toList();
    }

    public UserResponse get(UUID id) {
        return mapper.toResponse(findUser(id));
    }

    @Transactional
    public UserResponse create(UserRequest request) {
        String email = request.getEmail().strip().toLowerCase(Locale.ROOT);
        UUID id = repository.findAuthUserIdByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Email not found in Supabase Auth."));

        if (repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User already exists.");
        }

        User user = new User();
        user.setId(id);
        updateProfile(user, request, email);
        return mapper.toResponse(repository.save(user));
    }

    @Transactional
    public UserResponse update(UUID id, UserRequest request) {
        User user = findUser(id);
        updateProfile(user, request, request.getEmail().strip().toLowerCase(Locale.ROOT));
        return mapper.toResponse(user);
    }

    @Transactional
    public void delete(UUID id) {
        repository.delete(findUser(id));
    }

    private User findUser(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
    }

    private void updateProfile(User user, UserRequest request, String email) {
        user.setFullName(request.getFullName().strip());
        user.setEmail(email);
        user.setDepartment(findDepartment(request));
        user.setJobTitle(request.getJobTitle().strip());
    }

    private Department findDepartment(UserRequest request) {
        Long id = request.getDepartmentId();
        String name = request.getDepartment();
        if (id == null && (name == null || name.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Department is required.");
        }

        return (id != null ? departmentRepository.findById(id) : departmentRepository.findByName(name.strip()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found."));
    }
}
