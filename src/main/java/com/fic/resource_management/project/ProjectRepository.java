package com.fic.resource_management.project;

import com.fic.resource_management.project.model.Project;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    Page<Project> findByMembers_Id(Long userId, Pageable pageable);

    List<Project> findByMembers_Id(Long userId);
}
