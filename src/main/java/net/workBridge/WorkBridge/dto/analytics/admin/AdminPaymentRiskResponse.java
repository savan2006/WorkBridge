package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminPaymentRiskResponse {

    private Long failedPayments;

    private Long suspiciousPayments;

    private Long duplicatePayments;

}
