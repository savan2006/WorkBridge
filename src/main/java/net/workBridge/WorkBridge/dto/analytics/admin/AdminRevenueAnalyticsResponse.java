package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminRevenueAnalyticsResponse {

    private Double todayRevenue;

    private Double weeklyRevenue;

    private Double monthlyRevenue;

    private Double yearlyRevenue;

    private Double totalRevenue;

}
