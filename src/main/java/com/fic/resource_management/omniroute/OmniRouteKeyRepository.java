package com.fic.resource_management.omniroute;

import com.fic.resource_management.omniroute.model.OmniRouteKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OmniRouteKeyRepository extends JpaRepository<OmniRouteKey, String> {

    List<OmniRouteKey> findAllByUserId(UUID userId);

    Optional<OmniRouteKey> findByIdAndUserId(String id, UUID userId);
}
