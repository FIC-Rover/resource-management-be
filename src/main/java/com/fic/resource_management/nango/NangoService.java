package com.fic.resource_management.nango;

import com.fic.resource_management.nango.NangoClient.Integration;
import com.fic.resource_management.nango.mapper.NangoMapper;
import com.fic.resource_management.nango.model.NangoConnectSessionResponse;
import com.fic.resource_management.nango.model.NangoConnectionResponse;
import com.fic.resource_management.nango.model.NangoIntegrationResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NangoService {

    private final NangoClient client;
    private final NangoMapper mapper;

    public List<NangoIntegrationResponse> listIntegrations() {
        return client.listIntegrations().stream().map(mapper::toIntegrationResponse).toList();
    }

    public NangoConnectSessionResponse createConnectSession(String userId, String integrationId) {
        List<Integration> integrations = client.listIntegrations().stream()
                .filter(integration -> integrationId == null || integrationId.equals(integration.uniqueKey()))
                .toList();
        if (integrations.isEmpty()) {
            if (integrationId != null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nango integration is not configured.");
            }
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No Nango integrations are configured.");
        }
        List<String> integrationIds = integrations.stream()
                .filter(integration -> !integration.needsSetup())
                .map(Integration::uniqueKey).toList();
        if (integrationIds.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Complete the integration setup in Nango.");
        }
        return mapper.toConnectSessionResponse(client.createConnectSession(userId, integrationIds));
    }

    public List<NangoConnectionResponse> listConnections(String userId) {
        return client.listConnections(userId).stream().map(mapper::toConnectionResponse).toList();
    }
}
