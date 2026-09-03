package net.workBridge.WorkBridge.dto.admin;

import lombok.Data;

@Data
public class AdminDashboardSummaryResponse {

    private long totalUsers;

    private long totalWorkers;

    private long totalAdmins;

    private long totalServiceRequests;

    private long pendingRequests;

    private long activeRequests;

    private long workerCompletedRequests;

    private long completedRequests;

    private long closedRequests;

    private long cancelledRequests;

    private long successfulPayments;

    private Double totalPaymentAmount;

    private Double totalPlatformRevenue;

    private long totalRatings;

    private Double overallAverageRating;
}
