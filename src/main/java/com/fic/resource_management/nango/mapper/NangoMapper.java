package com.fic.resource_management.nango.mapper;

import com.fic.resource_management.nango.NangoClient.ConnectSession;
import com.fic.resource_management.nango.NangoClient.Connection;
import com.fic.resource_management.nango.NangoClient.Integration;
import com.fic.resource_management.nango.model.NangoConnectSessionResponse;
import com.fic.resource_management.nango.model.NangoConnectionResponse;
import com.fic.resource_management.nango.model.NangoIntegrationResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface NangoMapper {

    @Mapping(target = "id", source = "uniqueKey")
    @Mapping(target = "name", source = "displayName")
    NangoIntegrationResponse toIntegrationResponse(Integration integration);

    @Mapping(target = "connectUrl", source = "connectLink")
    NangoConnectSessionResponse toConnectSessionResponse(ConnectSession session);

    @Mapping(target = "integrationId", source = "providerConfigKey")
    NangoConnectionResponse toConnectionResponse(Connection connection);
}
