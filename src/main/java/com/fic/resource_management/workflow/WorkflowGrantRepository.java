package com.fic.resource_management.workflow;

import com.fic.resource_management.workflow.model.WorkflowGrant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowGrantRepository extends JpaRepository<WorkflowGrant, String> {
}
