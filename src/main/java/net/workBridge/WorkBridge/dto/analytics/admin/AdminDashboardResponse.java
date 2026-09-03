package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminDashboardResponse {

    // Users
    private Long totalUsers;

    // Workers
    private Long totalWorkers;
    private Long verifiedWorkers;
    private Long availableWorkers;
    private Long busyWorkers;

    // Requests
    private Long totalServiceRequests;
    private Long pendingRequests;
    private Long completedRequests;
    private Long cancelledRequests;
    private Long closedRequests;
    private Long activeRequests;
    private Long workerCompletedRequests;

    // Admins
    private Long totalAdmins;

    // Revenue
    private Double todayRevenue;
    private Double platformRevenue;
    private Double totalPlatformRevenue;

    // Ratings
    private Double averageRating;
    private Double overallAverageRating;
    private Long totalReviews;
    private Long totalRatings;

    // Payments
    private Long pendingPayments;
    private Long successfulPayments;
    private Double totalPaymentAmount;

}
