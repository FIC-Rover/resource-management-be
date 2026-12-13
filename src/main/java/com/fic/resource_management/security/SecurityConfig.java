package com.fic.resource_management.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        var authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");

        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);

        return http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/workflows/runtime/*").permitAll()

                        .requestMatchers(HttpMethod.GET, "/api/omniroute/models").hasAnyRole("viewer", "admin")
                        .requestMatchers(HttpMethod.GET, "/api/omniroute/me/keys").hasRole("viewer")
                        .requestMatchers(HttpMethod.POST, "/api/omniroute/me/keys").hasRole("viewer")
                        .requestMatchers(HttpMethod.PUT, "/api/omniroute/me/keys/*").hasRole("viewer")
                        .requestMatchers(HttpMethod.DELETE, "/api/omniroute/me/keys/*").hasRole("viewer")
                        .requestMatchers(HttpMethod.GET, "/api/omniroute/keys").hasRole("admin")
                        .requestMatchers(HttpMethod.DELETE, "/api/omniroute/keys/*").hasRole("admin")
                        .requestMatchers(HttpMethod.POST, "/api/workflows/chat").hasAnyRole("viewer", "admin")
                        .requestMatchers(HttpMethod.GET, "/api/integrations/me/connections").hasAnyRole("viewer", "admin")
                        .requestMatchers(HttpMethod.POST, "/api/integrations/me/connect-session", "/api/integrations/me/reconnect-session").hasAnyRole("viewer", "admin")
                        .requestMatchers(HttpMethod.DELETE, "/api/integrations/me/connections").hasAnyRole("viewer", "admin")
                        .requestMatchers(HttpMethod.GET, "/api/users", "/api/users/**", "/api/departments", "/api/departments/**", "/api/projects", "/api/projects/**").hasAnyRole("viewer", "admin")
                        .requestMatchers(HttpMethod.POST, "/api/users", "/api/departments", "/api/projects").hasRole("admin")
                        .requestMatchers(HttpMethod.PUT, "/api/users/*", "/api/departments/*", "/api/projects/*", "/api/projects/*/users/*").hasRole("admin")
                        .requestMatchers(HttpMethod.DELETE, "/api/users/*", "/api/departments/*", "/api/projects/*", "/api/projects/*/users/*").hasRole("admin")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${app.security.allowed-origins}") List<String> allowedOrigins) {
        var config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));

        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
