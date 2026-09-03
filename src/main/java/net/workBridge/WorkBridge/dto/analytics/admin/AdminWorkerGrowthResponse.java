package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminWorkerGrowthResponse {

    private Long newWorkersToday;

    private Long weeklyWorkers;

    private Long monthlyWorkers;

    private Long verifiedWorkerGrowth;

}
