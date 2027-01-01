package com.fic.resource_management.sandbox;

import com.fic.resource_management.sandbox.model.SandboxResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;

@Component
public class SandboxClient {

    private final RestClient client;

    SandboxClient(@Value("${app.sandbox.url}") String url) {
        var httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(65));
        this.client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    SandboxResponse create(String userId) {
        try {
            SandboxResponse response = client.post().uri("/sandboxes").header("X-Sandbox-User-Id", userId)
                    .retrieve().requiredBody(SandboxResponse.class);
            if (!StringUtils.hasText(response.sandboxId()) || response.expiresAt() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Sandbox service did not return the sandbox ID and expiry.");
            }
            return response;
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Sandbox service request failed.");
        }
    }
}
