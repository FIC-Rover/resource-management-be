package com.fic.resource_management.project;

import com.fic.resource_management.common.exception.AppException;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        Project project = repository.findById(id).orElseThrow(() -> AppException.notFound("Project not found."));
        return mapper.toResponse(project);
    }

    @Transactional
    public ProjectResponse create(ProjectRequest request) {
        String name = request.getName().strip();

        if (repository.existsByNameIgnoreCase(name)) {
            throw AppException.conflict("Project name already exists.");
        }

        Project project = repository.save(Project.builder().name(name).build());
        return mapper.toResponse(project);
    }

    @Transactional
    public ProjectResponse update(long id, ProjectRequest request) {
        Project project = repository.findById(id).orElseThrow(() -> AppException.notFound("Project not found."));
        String name = request.getName().strip();

        if (repository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw AppException.conflict("Project name already exists.");
        }

        project.setName(name);
        return mapper.toResponse(project);
    }

    @Transactional
    public void delete(long id) {
        Project project = repository.findById(id).orElseThrow(() -> AppException.notFound("Project not found."));
        repository.delete(project);
    }

    public List<UserResponse> findMembers(long id, int page, int size) {
        repository.findById(id).orElseThrow(() -> AppException.notFound("Project not found."));

        return userRepository.findByProjectId(id, PageRequest.of(page, size))
                .map(userMapper::toResponse)
                .getContent();
    }

    @Transactional
    public void addMember(long id, long userId) {
        Project project = repository.findById(id).orElseThrow(() -> AppException.notFound("Project not found."));
        User user = userRepository.findById(userId).orElseThrow(() -> AppException.notFound("User not found."));
        project.getMembers().add(user);
    }

    @Transactional
    public void removeMember(long id, long userId) {
        Project project = repository.findById(id).orElseThrow(() -> AppException.notFound("Project not found."));
        User user = userRepository.findById(userId).orElseThrow(() -> AppException.notFound("User not found."));
        project.getMembers().remove(user);
    }
}
