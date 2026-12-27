package com.fic.resource_management.omniroute.model;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.Instant;
import java.util.Set;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OmniRouteKeyRequest {

    @NotBlank
    @Size(max = 200)
    private String name;

    @NotEmpty
    @Size(max = 1000)
    private Set<@NotBlank String> modelIds;

    @Future
    private Instant expiresAt;
}
