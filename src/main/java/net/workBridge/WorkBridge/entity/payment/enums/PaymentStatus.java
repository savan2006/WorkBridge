package net.workBridge.WorkBridge.entity.payment.enums;

public enum PaymentStatus {

    // Payment record is created but payment has not started
    CREATED("created"),

    // Razorpay order is created and waiting for payment
    ORDER_CREATED("order_created"),

    // Payment is authorized but not captured yet
    AUTHORIZED("authorized"),

    // Payment is successfully captured
    CAPTURED("captured"),

    // Payment failed or was rejected
    FAILED("failed"),

    REFUNDED("refunded");

    private final String value;

    PaymentStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static PaymentStatus fromString(String value) {
        if (value == null) {
            return null;
        }
        for (PaymentStatus status : PaymentStatus.values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Invalid payment status: " + value);
    }
}
