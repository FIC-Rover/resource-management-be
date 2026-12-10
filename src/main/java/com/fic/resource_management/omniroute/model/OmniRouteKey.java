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
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @Column(name = "remote_key_id", nullable = false, unique = true, length = 100)
    private String remoteKeyId;

    @Column(nullable = false, length = 100)
    private String name;

    @ElementCollection
    @CollectionTable(name = "omniroute_key_models", joinColumns = @JoinColumn(name = "key_id"))
    @Column(name = "model", nullable = false, length = 200)
    private List<String> allowedModels;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false)
    private Instant expiresAt;
}
