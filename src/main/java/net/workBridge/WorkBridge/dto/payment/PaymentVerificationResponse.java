package net.workBridge.WorkBridge.dto.payment;

import lombok.Data;

@Data
public class PaymentVerificationResponse {

    private boolean success;

    private int status;

    private String message;

    private String paymentId;

    private String orderId;


    public PaymentVerificationResponse(
            boolean success,
            int status,
            String message,
            String paymentId,
            String orderId
    ) {
        this.success =
                success;

        this.status =
                status;

        this.message =
                message;

        this.paymentId =
                paymentId;

        this.orderId =
                orderId;
    }
}
