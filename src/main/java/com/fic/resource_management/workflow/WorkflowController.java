package com.fic.resource_management.workflow;

import com.fic.resource_management.workflow.model.WorkflowChatRequest;
import com.fic.resource_management.workflow.model.WorkflowChatResponse;
import com.fic.resource_management.workflow.model.WorkflowStepRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/workflows")
public class WorkflowController {

    private final WorkflowService service;

    @PostMapping("/chat")
    public ResponseEntity<WorkflowChatResponse> chat(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody WorkflowChatRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(service.chat(jwt.getSubject(), request));
    }

    @PostMapping("/runtime/{step}")
    public ResponseEntity<Object> execute(@RequestHeader(value = "X-Workflow-Token", required = false) String token,
                                          @PathVariable int step, @Valid @RequestBody WorkflowStepRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(service.execute(token, step, request));
    }
}
