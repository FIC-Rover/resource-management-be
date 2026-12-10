package com.fic.resource_management.project.mapper;

import com.fic.resource_management.project.model.Project;
import com.fic.resource_management.project.model.ProjectResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ProjectMapper {

    ProjectResponse toResponse(Project project);
}
