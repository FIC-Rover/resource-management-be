package com.fic.resource_management.nango;

import com.fic.resource_management.nango.mapper.NangoMapper;
import com.fic.resource_management.nango.model.NangoConnectSessionResponse;
import com.fic.resource_management.nango.model.NangoConnectionResponse;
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

    public NangoConnectSessionResponse createConnectSession(String userId) {
        List<String> integrationIds = client.listIntegrationIds();
        if (integrationIds.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No Nango integrations are configured.");
        }
        return mapper.toConnectSessionResponse(client.createConnectSession(userId, integrationIds));
    }

    public List<NangoConnectionResponse> listConnections(String userId) {
        return client.listConnections(userId).stream().map(mapper::toConnectionResponse).toList();
    }
}
