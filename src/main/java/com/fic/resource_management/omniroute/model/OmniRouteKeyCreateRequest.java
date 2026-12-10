package com.fic.resource_management.omniroute.model;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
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
    @Size(max = 100)
    private String name;

    @NotEmpty
    @Size(max = 100)
    private List<@NotBlank @Size(max = 200) String> allowedModels;

    @Future
    private Instant expiresAt;
}
