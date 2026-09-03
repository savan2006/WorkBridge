package net.workBridge.WorkBridge.entity.payment.enums;

/**
 * Enumeration of payment statuses in the WorkBridge payment lifecycle.
 */
public enum PaymentStatus {
    
    /**
     * Payment record created but no payment initiated yet.
     */
    CREATED("created"),
    
    /**
     * Razorpay order has been created, awaiting payment.
     */
    ORDER_CREATED("order_created"),
    
    /**
     * Payment authorized by gateway but not yet captured.
     */
    AUTHORIZED("authorized"),
    
    /**
     * Payment successfully captured and funds received.
     */
    CAPTURED("captured"),
    
    /**
     * Payment failed or rejected.
     */
    FAILED("failed"),
    
    /**
     * Payment was refunded.
     */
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
