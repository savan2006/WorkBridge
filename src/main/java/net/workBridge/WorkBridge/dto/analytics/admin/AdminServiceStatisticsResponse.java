package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class AdminServiceStatisticsResponse {

    // Most requested service
    private String mostRequestedService;

    // Least requested service
    private String leastRequestedService;

    // Top 10 services
    private List<String> top10Services;

    // Requests for every service
    private Map<String, Long> requestsPerService;

    // Growth compared with previous month
    private Double serviceGrowth;

}
