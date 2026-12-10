package com.fic.resource_management.omniroute.mapper;

import com.fic.resource_management.omniroute.model.OmniRouteKey;
import com.fic.resource_management.omniroute.model.OmniRouteKeyResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OmniRouteKeyMapper {
    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "apiKey", ignore = true)
    OmniRouteKeyResponse toResponse(OmniRouteKey key);
}
