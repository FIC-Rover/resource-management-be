package com.fic.resource_management.sandbox;

import com.fic.resource_management.sandbox.model.SandboxResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class SandboxService {

    private final SandboxClient client;

    public SandboxResponse create(String userId) {
        if (!StringUtils.hasText(userId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "JWT subject is required.");
        }
        return client.create(userId);
    }
}
