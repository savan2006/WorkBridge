package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

import java.util.List;

@Data
public class AdminWorkerPerformanceResponse {

    private Double acceptanceRate;

    private Double completionRate;

    private Double cancellationRate;

    private List<WorkerPerformanceItem> fastestWorkers;

    private List<WorkerPerformanceItem> slowestWorkers;


    @Data
    public static class WorkerPerformanceItem {

        private String workerId;

        private String userName;

        private String profession;

        private Double averageCompletionTimeHours;

        private Long completedJobs;

    }

}
