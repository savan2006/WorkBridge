package net.workBridge.WorkBridge.dto.analytics.publicapi;

import lombok.Data;

@Data
public class ServiceAnalyticsResponse {

    private String serviceName;

    private Long totalRequests;

    private Double averagePrice;

    private Double averageCompletionHours;

    private Double averageWorkerRating;

}
