package net.workBridge.WorkBridge.dto.payment;

import lombok.Data;

@Data
public class PaymentOrderResponse {

    private boolean success;

    private int status;

    private String message;

    private String orderId;

    private String keyId;

    private long amount;

    private String currency;

    private String requestId;


    public PaymentOrderResponse(
            boolean success,
            int status,
            String message,
            String orderId,
            String keyId,
            long amount,
            String currency,
            String requestId
    ) {
        this.success =
                success;

        this.status =
                status;

        this.message =
                message;

        this.orderId =
                orderId;

        this.keyId =
                keyId;

        this.amount =
                amount;

        this.currency =
                currency;

        this.requestId =
                requestId;
    }
}
