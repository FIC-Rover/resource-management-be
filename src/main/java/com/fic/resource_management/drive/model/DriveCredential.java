package com.fic.resource_management.drive.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor
@Table(name = "drive_credentials", schema = "drive_private")
public class DriveCredential {

    @Id
    private UUID userId;

    @Column(nullable = false, length = 4096)
    private String refreshToken;

    @Column(nullable = false, length = 4096)
    private String accessToken;

    @Column(nullable = false)
    private Instant expiresAt;
}
