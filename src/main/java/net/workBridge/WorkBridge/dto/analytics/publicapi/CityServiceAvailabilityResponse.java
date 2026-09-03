package net.workBridge.WorkBridge.dto.analytics.publicapi;

import lombok.Data;

import java.util.List;

@Data
public class CityServiceAvailabilityResponse {

    private String city;

    private Integer totalWorkers;

    private List<String> availableServices;

}
