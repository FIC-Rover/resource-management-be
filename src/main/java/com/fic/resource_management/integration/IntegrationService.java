package com.fic.resource_management.integration;

import com.fic.resource_management.common.exception.AppException;
import com.fic.resource_management.integration.model.IntegrationConnectionRequest;
import com.fic.resource_management.integration.model.IntegrationConnectionResponse;
import com.fic.resource_management.integration.model.IntegrationSessionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class IntegrationService {

    private static final int LOOKUP_SIZE = 100;
    private final NangoClient client;

    public List<IntegrationConnectionResponse> listConnections(String owner, int page, int size) {
        return client.listConnections(owner, null, page, size).stream()
                .map(NangoClient.Connection::toResponse).toList();
    }

    public IntegrationSessionResponse connect(String owner) {
        return client.createSession(owner);
    }

    public IntegrationSessionResponse reconnect(String owner, IntegrationConnectionRequest request) {
        requireOwner(owner, request);
        return client.reconnect(request);
    }

    public void disconnect(String owner, IntegrationConnectionRequest request) {
        requireOwner(owner, request);
        client.disconnect(request);
    }

    public IntegrationConnectionResponse requireConnection(String owner, IntegrationConnectionRequest request) {
        var connection = requireOwner(owner, request).toResponse();
        if (connection.isNeedsReconnect()) {
            throw AppException.conflict("Reconnect the integration before using this workflow.");
        }
        return connection;
    }

    private NangoClient.Connection requireOwner(String owner, IntegrationConnectionRequest request) {
        for (int page = 0; ; page++) {
            var connections = client.listConnections(owner, request.getConnectionId(), page, LOOKUP_SIZE);
            for (var connection : connections) {
                if (request.getIntegrationId().equals(connection.integrationId())
                        && request.getConnectionId().equals(connection.connectionId())) {
                    return connection;
                }
            }

            if (connections.size() < LOOKUP_SIZE) {
                throw AppException.notFound("Integration connection not found.");
            }
        }
    }
}
