package net.workBridge.WorkBridge.dto.analytics.worker;

import lombok.Data;

import java.util.Map;

@Data
public class WorkerServiceAnalyticsResponse {

    private String mostRequestedService;

    private String mostCompletedService;

    private Double monthlyPerformance;

    private Map<String, Integer> serviceDistribution;

}
