package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminWorkerRiskResponse {

    private Long frequentlyCancelledWorkers;

    private Long lowRatedWorkers;

    private Long workersWithNoReviews;

}
