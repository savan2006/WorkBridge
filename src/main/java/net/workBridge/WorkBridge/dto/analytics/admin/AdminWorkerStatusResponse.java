package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminWorkerStatusResponse {

    private Long availableWorkers;

    private Long busyWorkers;

    private Long verifiedWorkers;

    private Long unverifiedWorkers;

    private Long inactiveWorkers;

}
