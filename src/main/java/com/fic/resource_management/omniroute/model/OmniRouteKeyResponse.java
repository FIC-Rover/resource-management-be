package com.fic.resource_management.omniroute.model;

import lombok.*;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OmniRouteKeyResponse {

    private String id;

    private String name;

    private boolean active;

    private List<String> allowedModels;

    private Instant expiresAt;
}
