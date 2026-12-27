package com.fic.resource_management.drive;

import com.fic.resource_management.drive.model.DriveCredential;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

interface DriveCredentialRepository extends JpaRepository<DriveCredential, UUID> {
    @Modifying
    @Transactional
    @Query(value = """
            insert into drive_private.drive_credentials (user_id, refresh_token, access_token, expires_at)
            values (:userId, :refreshToken, :accessToken, :expiresAt)
            on conflict (user_id) do update set refresh_token = excluded.refresh_token,
                access_token = excluded.access_token, expires_at = excluded.expires_at
            """, nativeQuery = true)
    void upsert(UUID userId, String refreshToken, String accessToken, Instant expiresAt);

    @Modifying
    @Transactional
    @Query("""
            update DriveCredential credential set credential.refreshToken = :refreshToken,
                credential.accessToken = :accessToken, credential.expiresAt = :expiresAt
            where credential.userId = :userId and credential.refreshToken = :previousRefreshToken
            """)
    void updateTokens(UUID userId, String previousRefreshToken, String refreshToken, String accessToken, Instant expiresAt);
}
