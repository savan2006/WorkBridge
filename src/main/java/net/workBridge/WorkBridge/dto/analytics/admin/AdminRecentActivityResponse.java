package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

import java.util.List;

@Data
public class AdminRecentActivityResponse {

    private List<AdminRecentRequestResponse> latestRequests;

    private List<AdminRecentPaymentResponse> latestPayments;

    private List<AdminRecentRatingResponse> latestRatings;

    private List<AdminRecentWorkerResponse> latestWorkers;

    private List<AdminRecentUserResponse> latestUsers;

}
