package com.fic.resource_management.knowledge;

import com.fic.resource_management.knowledge.model.KnowledgeWorkspace;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface KnowledgeWorkspaceRepository extends JpaRepository<KnowledgeWorkspace, UUID> {
    List<KnowledgeWorkspace> findAllByOwnerIdAndIdNotOrderByCreatedAtAsc(UUID ownerId, UUID defaultId);
    Optional<KnowledgeWorkspace> findByIdAndOwnerId(UUID id, UUID ownerId);

    @Modifying
    @Transactional
    @Query(value = """
            insert into knowledge_private.workspaces (id, owner_id, base_id, name, created_at)
            values (:id, :ownerId, :baseId, 'Personal Knowledge', current_timestamp)
            on conflict (id) do nothing
            """, nativeQuery = true)
    void allocatePersonalWorkspace(UUID id, UUID ownerId, UUID baseId);
}
