package net.workBridge.WorkBridge.service.payment;

import com.razorpay.Utils;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class RazorpayPaymentVerificationService {

    private final RazorpayProperties razorpayProperties;


    public RazorpayPaymentVerificationService(
            RazorpayProperties razorpayProperties
    ) {
        this.razorpayProperties =
                razorpayProperties;
    }


    // ====================================================
    // VERIFY CHECKOUT PAYMENT
    // ====================================================

    public boolean verifyPaymentSignature(
            String orderId,
            String paymentId,
            String signature
    ) {

        if (orderId == null ||
                orderId.isBlank()) {

            return false;
        }


        if (paymentId == null ||
                paymentId.isBlank()) {

            return false;
        }


        if (signature == null ||
                signature.isBlank()) {

            return false;
        }


        String cleanOrderId =
                orderId.trim();

        String cleanPaymentId =
                paymentId.trim();

        String cleanSignature =
                signature.trim();


        JSONObject options =
                new JSONObject();


        options.put(
                "razorpay_order_id",
                cleanOrderId
        );


        options.put(
                "razorpay_payment_id",
                cleanPaymentId
        );


        options.put(
                "razorpay_signature",
                cleanSignature
        );


        try {

            return Utils.verifyPaymentSignature(
                    options,
                    razorpayProperties
                            .getKeySecret()
            );

        } catch (Exception exception) {

            /*
             * Signature verification failures are expected to
             * become a normal authentication/payment failure.
             *
             * Do not expose SDK exception details to the client —
             * but DO log them internally. A normal mismatch (wrong
             * signature) never reaches this catch block at all;
             * Utils.verifyPaymentSignature returns false for that on
             * its own. Landing here means something actually broke
             * (bad key config, SDK issue) — without this log, that
             * would look identical to routine failed payments and
             * could go unnoticed indefinitely.
             */
            log.error(
                    "Exception during Razorpay signature verification "
                            + "(orderId={}) - this is NOT a normal signature "
                            + "mismatch, investigate configuration/SDK issue",
                    cleanOrderId,
                    exception
            );

            return false;
        }
    }
}
