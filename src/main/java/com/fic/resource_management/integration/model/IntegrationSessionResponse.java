package com.fic.resource_management.integration.model;

import lombok.*;

import java.net.URI;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IntegrationSessionResponse {

    private String sessionToken;

    private URI connectUrl;
}
