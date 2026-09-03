package net.workBridge.WorkBridge.dto.analytics.worker;

import lombok.Data;

@Data
public class WorkerEarningResponse {

    private Double earnings;

    private Integer completedJobs;

    private Double averageJobValue;

}
