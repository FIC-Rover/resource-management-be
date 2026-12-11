package com.fic.resource_management.omniroute.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class OmniRouteModelResponse {

    private String provider;

    private String model;

    private String name;

    private String fullModel;

    private boolean available;
}
