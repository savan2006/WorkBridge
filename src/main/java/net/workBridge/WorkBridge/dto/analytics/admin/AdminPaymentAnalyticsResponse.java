package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminPaymentAnalyticsResponse {

    private Long successfulPayments;

    private Long pendingPayments;

    private Long failedPayments;

    private Long refundedPayments;

    private Double paymentSuccessRate;

}
