package net.workBridge.WorkBridge.dto.analytics.worker;

import lombok.Data;

@Data
public class WorkerPerformanceResponse {

    private Double acceptanceRate;

    private Double completionRate;

    private Double cancellationRate;

    private Double averageCompletionTime;

    private Double averageResponseTime;

}
