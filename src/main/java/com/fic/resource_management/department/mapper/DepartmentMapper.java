package com.fic.resource_management.department.mapper;

import com.fic.resource_management.department.model.Department;
import com.fic.resource_management.department.model.DepartmentResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface DepartmentMapper {

    DepartmentResponse toResponse(Department department);
}
