package net.workBridge.WorkBridge.service.payment;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import org.json.JSONObject;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import net.workBridge.WorkBridge.entity.payment.Payment;

@Service
@Slf4j
public class RazorpayOrderService {

    private final RazorpayClient razorpayClient;

    private final RazorpayProperties properties;


    public RazorpayOrderService(
            RazorpayClient razorpayClient,
            RazorpayProperties properties
    ) {
        this.razorpayClient =
                razorpayClient;

        this.properties =
                properties;
    }


    // ====================================================
    // CREATE ORDER
    // ====================================================

    public RazorpayOrderResult createOrder(
            ServiceRequest request
    ) {

        if (request == null) {

            throw new IllegalArgumentException(
                    "Service request is required."
            );
        }


        if (request.getId() == null) {

            throw new IllegalArgumentException(
                    "Service request ID is required."
            );
        }


        if (request.getFinalPrice() == null ||
                !Double.isFinite(
                        request.getFinalPrice()
                ) ||
                request.getFinalPrice() <= 0) {

            throw new IllegalArgumentException(
                    "Invalid payment amount."
            );
        }


        /*
         * Razorpay expects the amount in the smallest currency
         * unit. For INR this means paise.
         *
         * The current database model is still Double, so convert
         * it carefully before the complete BigDecimal migration.
         */
        BigDecimal amount =
                BigDecimal
                        .valueOf(
                                request.getFinalPrice()
                        )
                        .setScale(
                                2,
                                RoundingMode.HALF_UP
                        );


        if (amount.signum() <= 0) {

            throw new IllegalArgumentException(
                    "Payment amount must be greater than zero."
            );
        }


        long amountInSmallestUnit =
                amount
                        .movePointRight(2)
                        .longValueExact();


        String receipt =
                "WB-" +
                        request.getId()
                                .toHexString();


        JSONObject orderRequest =
                new JSONObject();


        orderRequest.put(
                "amount",
                amountInSmallestUnit
        );


        orderRequest.put(
                "currency",
                properties.getCurrency()
        );


        orderRequest.put(
                "receipt",
                receipt
        );


        JSONObject notes =
                new JSONObject();


        notes.put(
                "service_request_id",
                request.getId()
                        .toHexString()
        );


        if (request.getUserName() != null) {

            notes.put(
                    "user_name",
                    request.getUserName()
            );
        }


        orderRequest.put(
                "notes",
                notes
        );


        try {

            Order order =
                    razorpayClient
                            .orders
                            .create(
                                    orderRequest
                            );


            String orderId =
                    order.get(
                            "id"
                    );


            if (orderId == null ||
                    orderId.isBlank()) {

                log.error(
                        "Razorpay returned an empty order ID: requestId={}, receipt={}",
                        request.getId(),
                        receipt
                );

                throw new IllegalStateException(
                        "Razorpay returned an empty order ID."
                );
            }


            log.info(
                    "Razorpay order created via gateway: requestId={}, orderId={}, amount={}",
                    request.getId(),
                    orderId,
                    amountInSmallestUnit
            );

            return new RazorpayOrderResult(
                    orderId,
                    amountInSmallestUnit,
                    properties.getCurrency(),
                    receipt
            );

        } catch (RazorpayException exception) {

            log.error(
                    "Razorpay order creation API call failed: requestId={}, receipt={}",
                    request.getId(),
                    receipt,
                    exception
            );

            throw new IllegalStateException(
                    "Unable to create Razorpay order.",
                    exception
            );
        }
    }


    // ====================================================
    // RESULT
    // ====================================================

    public record RazorpayOrderResult(
            String orderId,
            long amount,
            String currency,
            String receipt
    ) {
    }
}
