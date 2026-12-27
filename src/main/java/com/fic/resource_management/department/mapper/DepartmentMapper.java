package com.fic.resource_management.department.mapper;

import com.fic.resource_management.department.model.Department;
import com.fic.resource_management.department.model.DepartmentResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DepartmentMapper {

    @Mapping(target = "leaderId", source = "leader.id")
    DepartmentResponse toResponse(Department department);
}
