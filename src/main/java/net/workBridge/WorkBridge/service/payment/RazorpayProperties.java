package net.workBridge.WorkBridge.service.payment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class RazorpayProperties {

    @Value("${workbridge.razorpay.key-id}")
    private String keyId;

    @Value("${workbridge.razorpay.key-secret}")
    private String keySecret;

    @Value("${workbridge.razorpay.webhook-secret}")
    private String webhookSecret;

    @Value("${workbridge.razorpay.currency:INR}")
    private String currency;


    public String getKeyId() {
        return keyId;
    }


    public String getKeySecret() {
        return keySecret;
    }


    public String getWebhookSecret() {
        return webhookSecret;
    }


    public String getCurrency() {
        return currency;
    }
}
