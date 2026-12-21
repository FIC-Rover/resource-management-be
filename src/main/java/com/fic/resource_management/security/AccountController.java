package com.fic.resource_management.security;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AccountController {

    @GetMapping("/api/auth/me")
    public ResponseEntity<Account> me(JwtAuthenticationToken authentication) {
        var jwt = authentication.getToken();
        String email = jwt.getClaimAsString("email");
        String name = WorkspaceIdentity.displayName(jwt);
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_admin"));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new Account(jwt.getSubject(), email, name, admin));
    }

    public record Account(String id, String email, String name, boolean admin) {}
}
