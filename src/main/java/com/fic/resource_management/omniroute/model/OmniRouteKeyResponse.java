package com.fic.resource_management.omniroute.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OmniRouteKeyResponse {

    private Long id;

    private String ownerSub;

    private String ownerName;

    private String name;

    private List<String> allowedModels;

    private boolean active;

    private Instant expiresAt;

    // Only populated by create; the secret is never stored in our database.
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String apiKey;
}
