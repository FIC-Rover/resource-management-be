package com.fic.resource_management.workflow.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

@Entity
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Table(name = "workflow_grants")
public class WorkflowGrant {

    @Id
    @Column(length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private String owner;

    @Column(nullable = false)
    private String integrationId;

    @Column(nullable = false)
    private String connectionId;

    private String method;

    @Column(length = 500)
    private String apiPath;
}
