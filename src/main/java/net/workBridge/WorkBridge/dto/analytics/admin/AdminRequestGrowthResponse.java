package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminRequestGrowthResponse {

    private Long dailyRequests;

    private Long weeklyRequests;

    private Long monthlyRequests;

    private Long yearlyRequests;

}
