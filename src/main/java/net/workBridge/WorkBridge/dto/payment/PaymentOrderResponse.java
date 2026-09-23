package net.workBridge.WorkBridge.dto.payment;

import lombok.Data;

@Data
public class PaymentOrderResponse {

    private boolean success;

    private int status;

    private String message;

    private String orderId;

    private long amount;

    private String currency;

    private String requestId;


    public PaymentOrderResponse(
            boolean success,
            int status,
            String message,
            String orderId,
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

        this.amount =
                amount;

        this.currency =
                currency;

        this.requestId =
                requestId;
    }
}
