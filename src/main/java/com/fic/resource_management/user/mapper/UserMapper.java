package com.fic.resource_management.user.mapper;

import com.fic.resource_management.user.model.User;
import com.fic.resource_management.user.model.UserResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserResponse toResponse(User user);
}
