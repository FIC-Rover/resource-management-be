package com.fic.resource_management.omniroute;

import com.fic.resource_management.omniroute.mapper.OmniRouteKeyMapper;
import com.fic.resource_management.omniroute.model.OmniRouteKey;
import com.fic.resource_management.omniroute.model.OmniRouteKeyCreateRequest;
import com.fic.resource_management.omniroute.model.OmniRouteKeyResponse;
import com.fic.resource_management.omniroute.model.OmniRouteModelResponse;
import com.fic.resource_management.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
    private final UserRepository userRepository;
    private final OmniRouteClient client;

    public List<OmniRouteModelResponse> listModels() {
        return client.listModels();
    }

    @Transactional
    public OmniRouteKeyResponse createKey(long userId, OmniRouteKeyCreateRequest request) {
        var user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
        Instant expiresAt = request.getExpiresAt() != null
                ? request.getExpiresAt() : Instant.now().plus(24, ChronoUnit.HOURS);
        String name = request.getName().strip();
        List<String> models = request.getAllowedModels().stream().map(String::strip).distinct().toList();
        var remote = client.createKey("user-" + userId + ": " + name, models, expiresAt);

        OmniRouteKey saved;
        try {
            saved = repository.saveAndFlush(OmniRouteKey.builder()
                    .user(user).remoteKeyId(remote.id()).name(name)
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

    public List<OmniRouteKeyResponse> listKeys(long userId, int page, int size) {
        if (!userRepository.existsById(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found.");
        }
        return repository.findByUser_Id(userId, PageRequest.of(page, size, Sort.by("id")))
                .map(mapper::toResponse).getContent();
    }

    @Transactional
    public void deleteKey(long userId, long keyId) {
        OmniRouteKey key = repository.findByIdAndUser_Id(keyId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Key not found for this user."));
        client.deleteKey(key.getRemoteKeyId());
        repository.delete(key);
    }
}
