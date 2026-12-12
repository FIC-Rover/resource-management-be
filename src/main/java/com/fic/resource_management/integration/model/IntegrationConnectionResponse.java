package com.fic.resource_management.integration.model;

import lombok.*;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IntegrationConnectionResponse {

    private String connectionId;

    private String integrationId;

    private String provider;

    private Instant createdAt;

    private boolean needsReconnect;
}
