package com.fic.resource_management.nango.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class NangoIntegrationResponse {

    private final String id;

    private final String name;

    private final String provider;

    private final List<String> missingFields;
}
