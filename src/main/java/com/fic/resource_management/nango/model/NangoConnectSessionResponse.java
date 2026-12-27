package com.fic.resource_management.nango.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

@Getter
@AllArgsConstructor
public class NangoConnectSessionResponse {

    private final String connectUrl;

    private final Instant expiresAt;
}
