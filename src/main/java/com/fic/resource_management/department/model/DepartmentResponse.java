package com.fic.resource_management.department.model;

import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class DepartmentResponse {

    private Long id;

    private String name;

    private UUID leaderId;
}
