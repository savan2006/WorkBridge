package net.workBridge.WorkBridge.dto.payment;

import lombok.Data;

@Data
public class PaymentResponse {

    private String requestId;

    private String userName;

    private String workerName;

    private Double workerPrice;

    private Double platformCharge;

    private Double finalPrice;

    private String paymentId;

    private String orderId;

    private String paymentStatus;

    private String completedAt;

}
