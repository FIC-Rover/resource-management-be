package com.fic.resource_management.security;

import org.springframework.security.oauth2.jwt.Jwt;

public final class WorkspaceIdentity {

    private WorkspaceIdentity() {}

    public static String ownerId(Jwt jwt) {
        var metadata = jwt.getClaimAsMap("app_metadata");
        var owner = metadata == null ? null : metadata.get("resource_management_owner_id");
        return owner instanceof String id && !id.isBlank() ? id : jwt.getSubject();
    }

    public static String displayName(Jwt jwt) {
        var metadata = jwt.getClaimAsMap("user_metadata");
        var fullName = metadata == null ? null : metadata.get("full_name");
        String email = jwt.getClaimAsString("email");
        return fullName instanceof String name && !name.isBlank() ? name.strip() : email;
    }
}
