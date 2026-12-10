package com.fic.resource_management.project;

import com.fic.resource_management.project.mapper.ProjectMapper;
import com.fic.resource_management.project.model.Project;
import com.fic.resource_management.project.model.ProjectRequest;
import com.fic.resource_management.project.model.ProjectResponse;
import com.fic.resource_management.user.UserRepository;
import com.fic.resource_management.user.mapper.UserMapper;
import com.fic.resource_management.user.model.User;
import com.fic.resource_management.user.model.UserResponse;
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
public class ProjectService {

    private final ProjectRepository repository;
    private final ProjectMapper mapper;
    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public List<ProjectResponse> findAll(int page, int size) {
        return repository.findAll(PageRequest.of(page, size, Sort.by("id")))
                .map(mapper::toResponse)
                .getContent();
    }

    public ProjectResponse get(long id) {
        return mapper.toResponse(findEntity(id));
    }

    @Transactional
    public ProjectResponse create(ProjectRequest request) {
        String name = request.getName().strip();

        if (repository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Project name already exists.");
        }

        Project project = repository.save(Project.builder().name(name).build());
        return mapper.toResponse(project);
    }

    @Transactional
    public ProjectResponse update(long id, ProjectRequest request) {
        Project project = findEntity(id);
        String name = request.getName().strip();

        if (repository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Project name already exists.");
        }

        project.setName(name);
        return mapper.toResponse(project);
    }

    @Transactional
    public void delete(long id) {
        repository.delete(findEntity(id));
    }

    public List<UserResponse> findMembers(long id, int page, int size) {
        findEntity(id);

        return userRepository.findByProjectId(id, PageRequest.of(page, size))
                .map(userMapper::toResponse)
                .getContent();
    }

    @Transactional
    public void addMember(long id, long userId) {
        Project project = findEntity(id);
        project.getMembers().add(findUser(userId));
    }

    @Transactional
    public void removeMember(long id, long userId) {
        Project project = findEntity(id);
        project.getMembers().remove(findUser(userId));
    }

    private Project findEntity(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found."));
    }

    private User findUser(long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
    }
}
