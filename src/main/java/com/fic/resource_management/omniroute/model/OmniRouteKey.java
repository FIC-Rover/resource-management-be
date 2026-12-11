package com.fic.resource_management.omniroute.model;

import com.fic.resource_management.user.model.User;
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
@Table(name = "omniroute_keys")
public class OmniRouteKey {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false, updatable = false)
    private User user;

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
