package com.fic.resource_management.drive;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;
import java.util.stream.StreamSupport;

@Service
class DriveAuthorization {
    private static final String SCOPE = "https://www.googleapis.com/auth/drive";
    private static final String SALT = "a372f50b7df18c36c864ebdea89b36c1";

    private final DriveCredentialRepository credentials;
    private final RestClient client;
    private final String supabaseUrl;
    private final String supabaseKey;
    private final String clientId;
    private final String clientSecret;
    private final String encryptionKey;

    DriveAuthorization(DriveCredentialRepository credentials, @Value("${SUPABASE_URL}") String supabaseUrl,
                       @Value("${DRIVE_SUPABASE_PUBLISHABLE_KEY:}") String supabaseKey,
                       @Value("${DRIVE_GOOGLE_CLIENT_ID:}") String clientId,
                       @Value("${DRIVE_GOOGLE_CLIENT_SECRET:}") String clientSecret,
                       @Value("${DRIVE_TOKEN_ENCRYPTION_KEY:}") String encryptionKey) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.client = RestClient.builder().requestFactory(factory).build();
        this.credentials = credentials;
        this.supabaseUrl = supabaseUrl;
        this.supabaseKey = supabaseKey;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.encryptionKey = encryptionKey;
    }

    static ResponseStatusException consentRequired() {
        return new ResponseStatusException(HttpStatus.PRECONDITION_REQUIRED, "Authorize Google Drive to continue.");
    }

    void connect(Jwt jwt, String refreshToken) {
        UUID userId = userId(jwt);
        TextEncryptor cipher = cipher(userId);
        GoogleToken token = refresh(refreshToken);
        try {
            String subject = client.get().uri("https://openidconnect.googleapis.com/v1/userinfo")
                    .headers(headers -> headers.setBearerAuth(token.accessToken())).retrieve()
                    .requiredBody(JsonNode.class).path("sub").asString("");
            JsonNode identities = client.get().uri(supabaseUrl + "/auth/v1/user")
                    .header("apikey", supabaseKey).headers(headers -> headers.setBearerAuth(jwt.getTokenValue()))
                    .retrieve().requiredBody(JsonNode.class).path("identities");
            boolean matches = !subject.isBlank() && StreamSupport.stream(identities.spliterator(), false)
                    .anyMatch(identity -> "google".equals(identity.path("provider").asString(""))
                            && subject.equals(identity.path("provider_id").asString(
                            identity.path("identity_data").path("sub").asString(""))));
            if (!matches) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Use the Google account you signed in with.");
            }
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not verify your Google account.");
        }
        save(userId, cipher, refreshToken, token);
    }

    String accessToken(Jwt jwt) {
        UUID userId = userId(jwt);
        TextEncryptor cipher = cipher(userId);
        var entry = credentials.findById(userId).orElseThrow(DriveAuthorization::consentRequired);
        if (entry.getExpiresAt().isAfter(Instant.now().plusSeconds(60))) {
            return cipher.decrypt(entry.getAccessToken());
        }
        String refreshToken = cipher.decrypt(entry.getRefreshToken());
        GoogleToken token = refresh(refreshToken);
        String nextRefresh = token.refreshToken() == null ? entry.getRefreshToken() : cipher.encrypt(token.refreshToken());
        credentials.updateTokens(userId, entry.getRefreshToken(), nextRefresh,
                cipher.encrypt(token.accessToken()), Instant.now().plusSeconds(token.expiresIn()));
        return token.accessToken();
    }

    private GoogleToken refresh(String refreshToken) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        form.add("refresh_token", refreshToken);
        form.add("grant_type", "refresh_token");
        try {
            GoogleToken token = client.post().uri("https://oauth2.googleapis.com/token")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().requiredBody(GoogleToken.class);
            if (token.scope() != null && !Arrays.asList(token.scope().split(" ")).contains(SCOPE)) {
                throw consentRequired();
            }
            return token;
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 400 && exception.getResponseBodyAsString().contains("invalid_grant")) {
                throw consentRequired();
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not refresh Google Drive access.");
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not refresh Google Drive access.");
        }
    }

    private void save(UUID userId, TextEncryptor cipher, String refreshToken, GoogleToken token) {
        String nextRefresh = token.refreshToken() == null ? refreshToken : token.refreshToken();
        credentials.upsert(userId, cipher.encrypt(nextRefresh), cipher.encrypt(token.accessToken()),
                Instant.now().plusSeconds(token.expiresIn()));
    }

    private TextEncryptor cipher(UUID userId) {
        if (clientId.isBlank() || clientSecret.isBlank() || supabaseKey.isBlank() || encryptionKey.length() < 32) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Google Drive is not configured on the server.");
        }
        return Encryptors.delux(encryptionKey + userId, SALT);
    }

    private UUID userId(Jwt jwt) {
        try {
            return UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "A valid Supabase user ID is required.");
        }
    }

    private record GoogleToken(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("refresh_token") String refreshToken,
            @JsonProperty("expires_in") long expiresIn, String scope) {
    }
}
