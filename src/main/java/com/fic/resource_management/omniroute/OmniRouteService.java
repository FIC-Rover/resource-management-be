package com.fic.resource_management.omniroute;

import com.fic.resource_management.omniroute.mapper.OmniRouteKeyMapper;
import com.fic.resource_management.omniroute.model.*;
import com.fic.resource_management.user.UserRepository;
import com.fic.resource_management.user.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OmniRouteService {

    private final UserRepository userRepository;
    private final OmniRouteKeyRepository keyRepository;
    private final OmniRouteClient client;
    private final OmniRouteKeyMapper mapper;

    @Value("${app.omniroute.url}")
    private String url;

    public List<OmniRouteModel> catalog(UUID userId) {
        findUser(userId);
        return listDirectModels("alias");
    }

    public List<OmniRouteKeyResponse> listKeys(UUID userId) {
        Set<String> ids = keyRepository.findAllByUserId(userId).stream()
                .map(OmniRouteKey::getId).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return List.of();
        }
        return client.listKeys().stream().filter(key -> ids.contains(key.getId())).toList();
    }

    @Transactional
    public OmniRouteIssuedKeyResponse issueKey(UUID userId, OmniRouteKeyRequest request) {
        User user = findUser(userId);
        validateModels(request.getModelIds());
        var createdKey = client.createKey(policy(request), request.getModelIds());
        OmniRouteKey key = new OmniRouteKey();
        key.setId(createdKey.id());
        key.setUser(user);
        try {
            keyRepository.saveAndFlush(key);
        } catch (DataAccessException ex) {
            client.revokeKey(key.getId());
            throw ex;
        }
        return mapper.toIssuedResponse(createdKey, url.replaceFirst("/+$", "") + "/v1");
    }

    public void updateKey(UUID userId, String id, OmniRouteKeyRequest request) {
        OmniRouteKey key = findKey(userId, id);
        validateModels(request.getModelIds());
        Map<String, Object> policy = policy(request);
        policy.put("allowAutoCombos", false);
        client.updateKey(key.getId(), policy);
    }

    @Transactional
    public void revokeKey(UUID userId, String id) {
        OmniRouteKey key = findKey(userId, id);
        client.revokeKey(key.getId());
        keyRepository.delete(key);
    }

    private void validateModels(Set<String> modelIds) {
        Set<String> availableModelIds = listDirectModels("dual").stream()
                .map(OmniRouteModel::getId).collect(Collectors.toSet());
        if (!availableModelIds.containsAll(modelIds)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown OmniRoute model.");
        }
    }

    private List<OmniRouteModel> listDirectModels(String prefix) {
        return client.listModels(prefix).stream()
                .filter(model -> model.getId() != null && model.getProvider() != null
                        && !"combo".equals(model.getProvider()) && !model.getId().startsWith("auto/") && !model.getId().contains("*"))
                .toList();
    }

    private Map<String, Object> policy(OmniRouteKeyRequest request) {
        Map<String, Object> policy = new HashMap<>();
        policy.put("name", request.getName().strip());
        policy.put("modelAccessMode", "restricted");
        policy.put("allowedModels", request.getModelIds());
        policy.put("allowedCombos", List.of());
        policy.put("expiresAt", request.getExpiresAt() == null ? null : request.getExpiresAt().toString());
        return policy;
    }

    private OmniRouteKey findKey(UUID userId, String id) {
        return keyRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OmniRoute API key not found."));
    }

    private User findUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
    }
}
