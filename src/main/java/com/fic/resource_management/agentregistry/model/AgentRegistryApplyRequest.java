package com.fic.resource_management.agentregistry.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

public record AgentRegistryApplyRequest(@NotBlank String name, @NotBlank String tag, @NotNull Map<String, Object> spec) {
}
