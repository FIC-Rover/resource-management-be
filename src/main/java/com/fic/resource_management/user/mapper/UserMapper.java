package com.fic.resource_management.user.mapper;

import com.fic.resource_management.user.model.User;
import com.fic.resource_management.user.model.UserResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "departmentId", source = "department.id")
    @Mapping(target = "department", source = "department.name")
    UserResponse toResponse(User user);
}
