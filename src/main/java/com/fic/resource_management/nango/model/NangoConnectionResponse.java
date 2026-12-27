package com.fic.resource_management.nango.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

@Getter
@AllArgsConstructor
public class NangoConnectionResponse {

    private final String connectionId;

    private final String integrationId;

    private final String provider;

    private final Instant createdAt;
}
