package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminCompletionAnalyticsResponse {

    private Double completionPercentage;

    private Double cancellationPercentage;

    private Double pendingPercentage;

}
