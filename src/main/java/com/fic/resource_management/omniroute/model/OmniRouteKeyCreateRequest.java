package com.fic.resource_management.omniroute.model;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OmniRouteKeyCreateRequest {

    @NotBlank
    private String name;

    @NotEmpty
    private List<@NotBlank String> allowedModels;

    @Future
    private Instant expiresAt;
}
