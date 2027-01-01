package com.fic.resource_management.knowledge;

import com.fic.resource_management.knowledge.model.KnowledgeWorkspace;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
class KnowledgeWorkspaceService {

    private final KnowledgeWorkspaceRepository repository;
    private final WeKnoraClient client;

    List<Workspace> list(String subject) {
        UUID ownerId = owner(subject);
        return repository.findAllByOwnerIdAndIdNotOrderByCreatedAtAsc(ownerId, KnowledgeService.knowledgeBaseId(ownerId)).stream()
                .map(KnowledgeWorkspaceService::workspace).toList();
    }

    Workspace create(String subject, String name) {
        String cleaned = name.strip();
        if (cleaned.isEmpty() || cleaned.chars().anyMatch(Character::isISOControl)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid workspace name.");
        }
        return workspace(repository.save(new KnowledgeWorkspace(owner(subject), cleaned)));
    }

    Scope resolve(String subject, UUID workspaceId) {
        UUID ownerId = owner(subject);
        String externalUser = "comhub:" + ownerId;
        UUID legacyId = KnowledgeService.knowledgeBaseId(ownerId);
        if (workspaceId == null || workspaceId.equals(legacyId)) {
            return repository.findByIdAndOwnerId(legacyId, ownerId)
                    .map(workspace -> new Scope(workspace.getBaseId().toString(), null, externalUser + ":" + workspace.getBaseId()))
                    .orElseGet(() -> new Scope(legacyId.toString(), null, externalUser));
        }

        KnowledgeWorkspace workspace = repository.findByIdAndOwnerId(workspaceId, ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found."));
        String id = workspace.getBaseId().toString();
        return new Scope(id, workspace.getName(), externalUser + ":" + id);
    }

    Scope forUpload(String subject, UUID workspaceId) {
        Scope scope = resolve(subject, workspaceId);
        UUID ownerId = owner(subject);
        UUID legacyId = KnowledgeService.knowledgeBaseId(ownerId);
        if (legacyId.toString().equals(scope.baseId()) && client.findBase(scope.baseId()) == null) {
            // WeKnora soft-deletes base IDs. Allocate a fresh one even when the old row is still being cleaned up.
            repository.allocatePersonalWorkspace(legacyId, ownerId, UUID.randomUUID());
            return resolve(subject, workspaceId);
        }
        return scope;
    }

    private static UUID owner(String subject) {
        try {
            return UUID.fromString(subject);
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid user identity.");
        }
    }

    private static Workspace workspace(KnowledgeWorkspace entity) {
        return new Workspace(entity.getId(), entity.getName());
    }

    record Scope(String baseId, String workspaceName, String externalUser) { }
    record Workspace(UUID id, String name) { }
}
