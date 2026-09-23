package net.workBridge.WorkBridge.dto.payment;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/*
 * There is no real payment gateway behind this anymore. These are
 * the "dummy card" fields collected on the checkout page — nothing
 * here is validated against a real card network. Any well-formed
 * input is accepted and the payment is always marked successful,
 * matching the rest of the dummy checkout flow.
 */
@Data
public class DummyPaymentVerificationRequest {

    @NotBlank(
            message = "Order ID is required"
    )
    private String orderId;


    @NotBlank(
            message = "Cardholder name is required"
    )
    private String cardHolderName;


    @NotBlank(
            message = "Card number is required"
    )
    private String cardNumber;


    @NotBlank(
            message = "Expiry month is required"
    )
    private String expiryMonth;


    @NotBlank(
            message = "Expiry year is required"
    )
    private String expiryYear;


    @NotBlank(
            message = "CVV is required"
    )
    private String cvv;
}
