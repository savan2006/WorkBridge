package net.workBridge.WorkBridge.service.payment;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RazorpayConfig {

    @Bean
    public RazorpayClient razorpayClient(
            RazorpayProperties properties
    ) {

        if (properties.getKeyId() == null ||
                properties.getKeyId().isBlank()) {

            throw new IllegalStateException(
                    "RAZORPAY_KEY_ID is not configured."
            );
        }


        if (properties.getKeySecret() == null ||
                properties.getKeySecret().isBlank()) {

            throw new IllegalStateException(
                    "RAZORPAY_KEY_SECRET is not configured."
            );
        }

        if (properties.getWebhookSecret() == null ||
                properties.getWebhookSecret().isBlank()) {

            throw new IllegalStateException(
                    "RAZORPAY_WEBHOOK_SECRET is not configured."
            );
        }


        try {

            return new RazorpayClient(
                    properties.getKeyId(),
                    properties.getKeySecret()
            );

        } catch (RazorpayException exception) {

            throw new IllegalStateException(
                    "Unable to initialize Razorpay client.",
                    exception
            );
        }
    }
}
