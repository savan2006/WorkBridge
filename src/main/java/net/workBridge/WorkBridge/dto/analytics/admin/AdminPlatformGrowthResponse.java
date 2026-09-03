package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminPlatformGrowthResponse {

    private Double overallGrowthPercentage;

    private Double monthlyGrowth;

    private Double yearlyGrowth;

}
