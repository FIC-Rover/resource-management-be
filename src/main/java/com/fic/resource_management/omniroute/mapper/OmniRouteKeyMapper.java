package com.fic.resource_management.omniroute.mapper;

import com.fic.resource_management.omniroute.OmniRouteClient.CreatedKey;
import com.fic.resource_management.omniroute.model.OmniRouteIssuedKeyResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OmniRouteKeyMapper {

    @Mapping(target = "apiKey", source = "key.key")
    OmniRouteIssuedKeyResponse toIssuedResponse(CreatedKey key, String baseUrl);
}
