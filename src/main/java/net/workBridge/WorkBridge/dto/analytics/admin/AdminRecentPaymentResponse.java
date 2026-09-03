package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminRecentPaymentResponse {

    private String paymentId;

    private String userName;

    private Double amount;

    private String paymentStatus;

    private LocalDateTime createdAt;

}
