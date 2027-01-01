package com.fic.resource_management.sandbox.model;

import java.time.Instant;

public record SandboxResponse(String sandboxId, Instant expiresAt) {
}
