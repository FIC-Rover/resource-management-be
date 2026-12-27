package com.fic.resource_management.nango.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class NangoConnectionResponse {

    private final String connectionId;

    private final String integrationId;

    private final String provider;
}
