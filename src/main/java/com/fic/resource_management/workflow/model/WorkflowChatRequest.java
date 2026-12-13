package com.fic.resource_management.workflow.model;

import com.fic.resource_management.integration.model.IntegrationConnectionRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record WorkflowChatRequest(
        @NotBlank @Size(max = 2000) String message,
        @NotNull @Size(max = 10) List<@NotNull @Valid IntegrationConnectionRequest> connections
) {
}
