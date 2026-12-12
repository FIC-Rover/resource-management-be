package com.fic.resource_management.omniroute.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.List;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "omniroute_keys", indexes = @Index(name = "idx_omniroute_keys_owner_sub", columnList = "owner_sub"))
public class OmniRouteKey {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private String ownerSub;

    @Column(nullable = false)
    private String ownerName;

    @Column(nullable = false, unique = true)
    private String remoteKeyId;

    @Column(nullable = false)
    private String name;

    @ElementCollection
    @Column(nullable = false)
    private List<String> allowedModels;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false)
    private Instant expiresAt;
}
