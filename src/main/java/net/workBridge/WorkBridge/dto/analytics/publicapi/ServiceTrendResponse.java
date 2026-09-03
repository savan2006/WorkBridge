package net.workBridge.WorkBridge.dto.analytics.publicapi;

import lombok.Data;

@Data
public class ServiceTrendResponse {

    private String serviceName;

    private Long totalRequests;

}
