package com.fic.resource_management.workflow.model;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record WorkflowStepRequest(
        @NotNull @Size(max = 20) Map<String, String> pathParams,
        @NotNull @Size(max = 50) Map<String, Object> query,
        Object body
) {
}
