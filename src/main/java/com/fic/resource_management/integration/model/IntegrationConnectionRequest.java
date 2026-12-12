package com.fic.resource_management.integration.model;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IntegrationConnectionRequest {

    @NotBlank
    private String integrationId;

    @NotBlank
    private String connectionId;
}
