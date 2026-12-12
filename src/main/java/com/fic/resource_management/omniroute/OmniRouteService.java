package com.fic.resource_management.omniroute;

import com.fic.resource_management.common.exception.AppException;
import com.fic.resource_management.omniroute.mapper.OmniRouteKeyMapper;
import com.fic.resource_management.omniroute.model.OmniRouteKey;
import com.fic.resource_management.omniroute.model.OmniRouteKeyRequest;
import com.fic.resource_management.omniroute.model.OmniRouteKeyResponse;
import com.fic.resource_management.omniroute.model.OmniRouteModelResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OmniRouteService {

    private final OmniRouteKeyRepository repository;
    private final OmniRouteKeyMapper mapper;
    private final OmniRouteClient client;

    public List<OmniRouteModelResponse> listModels() {
        return client.listModels();
    }

    @Transactional
    public OmniRouteKeyResponse createKey(String ownerSub, String ownerName, OmniRouteKeyRequest request) {
        Instant expiresAt = request.getExpiresAt() != null
                ? request.getExpiresAt() : Instant.now().plus(24, ChronoUnit.HOURS);

        String name = request.getName().strip();
        List<String> models = request.getAllowedModels().stream().map(String::strip).distinct().toList();
        var remote = client.createKey(ownerSub + ": " + name, models, expiresAt);

        OmniRouteKey saved;
        try {
            saved = repository.saveAndFlush(OmniRouteKey.builder()
                    .ownerSub(ownerSub).ownerName(ownerName).remoteKeyId(remote.id()).name(name)
                    .allowedModels(models).active(true).expiresAt(expiresAt).build());
        } catch (RuntimeException exception) {
            // Delete the remote key if saving its local metadata fails.
            try {
                client.deleteKey(remote.id());
            } catch (RuntimeException cleanupFailure) {
                log.error("Delete OmniRoute key {} manually: local persistence and cleanup failed.", remote.id());
            }
            throw exception;
        }

        OmniRouteKeyResponse response = mapper.toResponse(saved);
        response.setApiKey(remote.key());
        return response;
    }

    public List<OmniRouteKeyResponse> listKeys(String ownerSub, int page, int size) {
        return repository.findByOwnerSub(ownerSub, PageRequest.of(page, size, Sort.by("id")))
                .map(mapper::toResponse).getContent();
    }

    public List<OmniRouteKeyResponse> listAllKeys(int page, int size) {
        return repository.findAll(PageRequest.of(page, size, Sort.by("id")))
                .map(mapper::toResponse).getContent();
    }

    @Transactional
    public OmniRouteKeyResponse updateKey(String ownerSub, long keyId, OmniRouteKeyRequest request) {
        OmniRouteKey key = repository.findByIdAndOwnerSub(keyId, ownerSub)
                .orElseThrow(() -> AppException.notFound("Key not found."));
        String name = request.getName().strip();
        List<String> models = request.getAllowedModels().stream().map(String::strip).distinct().toList();
        Instant expiresAt = request.getExpiresAt() != null ? request.getExpiresAt() : key.getExpiresAt();

        client.updateKey(key.getRemoteKeyId(), ownerSub + ": " + name, models, expiresAt);
        key.setName(name);
        key.setAllowedModels(models);
        key.setExpiresAt(expiresAt);
        return mapper.toResponse(repository.saveAndFlush(key));
    }

    @Transactional
    public void deleteAnyKey(long keyId) {
        OmniRouteKey key = repository.findById(keyId)
                .orElseThrow(() -> AppException.notFound("Key not found."));
        client.deleteKey(key.getRemoteKeyId());
        repository.delete(key);
    }

    @Transactional
    public void deleteKey(String ownerSub, long keyId) {
        OmniRouteKey key = repository.findByIdAndOwnerSub(keyId, ownerSub)
                .orElseThrow(() -> AppException.notFound("Key not found."));

        client.deleteKey(key.getRemoteKeyId());
        repository.delete(key);
    }
}
