package com.fic.resource_management.omniroute.model;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OmniRouteIssuedKeyResponse {

    private String id;

    private String apiKey;

    private String baseUrl;
}
