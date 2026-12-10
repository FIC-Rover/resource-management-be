package com.fic.resource_management.omniroute;

import com.fic.resource_management.omniroute.model.OmniRouteKey;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OmniRouteKeyRepository extends JpaRepository<OmniRouteKey, Long> {
    Page<OmniRouteKey> findByUser_Id(Long userId, Pageable pageable);

    Optional<OmniRouteKey> findByIdAndUser_Id(Long id, Long userId);

    boolean existsByUser_Id(Long userId);
}
