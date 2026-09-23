package net.workBridge.WorkBridge.service.payment;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.entity.payment.Payment;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.entity.payment.enums.PaymentStatus;
import net.workBridge.WorkBridge.repository.payment.PaymentRepository;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import org.bson.types.ObjectId;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.UUID;

/*
 * Replaces the previous external payment-gateway order creation service. There
 * is no external payment gateway anymore — this just mints a local
 * "order" reference so the rest of the payment/checkout flow (which
 * is keyed off an order ID) keeps working unchanged. The
 * the existing payment-reference fields
 * field names on Payment and ServiceRequest are kept as-is (rather
 * than renamed everywhere) purely to avoid touching every repository,
 * analytics query and notification that reads them — they now just
 * mean "the dummy gateway's order/payment reference".
 */
@Service
@Slf4j
public class DummyPaymentOrderService {

    private static final String CURRENCY = "INR";

    private final PaymentRepository paymentRepository;

    private final ServiceRequestRepository serviceRequestRepository;


    public DummyPaymentOrderService(
            PaymentRepository paymentRepository,
            ServiceRequestRepository serviceRequestRepository
    ) {
        this.paymentRepository =
                paymentRepository;

        this.serviceRequestRepository =
                serviceRequestRepository;
    }


    // ====================================================
    // CREATE PAYMENT ORDER
    // ====================================================

    public OrderCreationResult createOrder(
            ObjectId requestId,
            String userName
    ) {

        if (requestId == null) {

            throw new IllegalArgumentException(
                    "Service request ID is required."
            );
        }


        if (userName == null ||
                userName.isBlank()) {

            throw new IllegalArgumentException(
                    "Username is required."
            );
        }


        ServiceRequest request =
                serviceRequestRepository
                        .findById(
                                requestId
                        )
                        .orElse(null);


        if (request == null) {

            throw new IllegalArgumentException(
                    "Service request not found."
            );
        }


        // ------------------------------------------------
        // Ownership
        // ------------------------------------------------

        if (request.getUserName() == null ||
                !request.getUserName()
                        .equals(
                                userName
                        )) {

            throw new SecurityException(
                    "You are not allowed to pay for this request."
            );
        }


        // ------------------------------------------------
        // State
        // ------------------------------------------------

        if (request.getStatus()
                != ServiceRequestStatus.PAYMENT_PENDING) {

            throw new IllegalStateException(
                    "Payment is not available for this request."
            );
        }


        // ------------------------------------------------
        // Validate amount
        // ------------------------------------------------

        if (request.getFinalPrice() == null ||
                !Double.isFinite(
                        request.getFinalPrice()
                ) ||
                request.getFinalPrice() <= 0) {

            throw new IllegalStateException(
                    "Invalid payment amount."
            );
        }


        BigDecimal amount =
                BigDecimal
                        .valueOf(
                                request.getFinalPrice()
                        )
                        .setScale(
                                2,
                                RoundingMode.HALF_UP
                        );


        long amountInSmallestUnit =
                amount
                        .movePointRight(2)
                        .longValueExact();


        // =================================================
        // EXISTING PAYMENT
        // =================================================

        Payment existingPayment =
                paymentRepository
                        .findByServiceRequestId(
                                request.getId()
                        )
                        .orElse(null);


        if (existingPayment != null) {

            if (existingPayment
                    .getRazorpayOrderId() != null &&
                    !existingPayment
                            .getRazorpayOrderId()
                            .isBlank()) {

                return new OrderCreationResult(
                        existingPayment
                                .getRazorpayOrderId(),
                        amountInSmallestUnit,
                        CURRENCY,
                        request.getId()
                                .toHexString()
                );
            }


            if (existingPayment.getStatus()
                    == PaymentStatus.CAPTURED) {

                throw new IllegalStateException(
                        "Payment has already been completed."
                );
            }
        }


        // =================================================
        // EXISTING REQUEST ORDER
        // =================================================

        if (request.getOrderId() != null &&
                !request.getOrderId().isBlank()) {

            return new OrderCreationResult(
                    request.getOrderId(),
                    amountInSmallestUnit,
                    CURRENCY,
                    request.getId()
                            .toHexString()
            );
        }


        // =================================================
        // CREATE DUMMY ORDER
        // =================================================

        String dummyOrderId =
                "dummy_order_" +
                        UUID.randomUUID()
                                .toString()
                                .replace(
                                        "-",
                                        ""
                                );


        LocalDateTime now =
                LocalDateTime.now();


        // =================================================
        // CREATE PAYMENT RECORD
        // =================================================

        Payment payment =
                existingPayment;


        if (payment == null) {

            payment =
                    new Payment();


            payment.setServiceRequestId(
                    request.getId()
            );


            payment.setCreatedAt(
                    now
            );
        }


        payment.setAmount(
                request.getFinalPrice()
        );


        payment.setPaymentMethod(
                "DUMMY"
        );


        payment.setRazorpayOrderId(
                dummyOrderId
        );


        payment.setStatus(
                PaymentStatus.ORDER_CREATED
        );


        try {

            payment =
                    paymentRepository.save(
                            payment
                    );

        } catch (DuplicateKeyException exception) {

            Payment concurrentPayment =
                    paymentRepository
                            .findByServiceRequestId(
                                    request.getId()
                            )
                            .orElse(null);


            if (concurrentPayment != null &&
                    concurrentPayment
                            .getRazorpayOrderId() != null &&
                    !concurrentPayment
                            .getRazorpayOrderId()
                            .isBlank()) {

                log.info(
                        "Concurrent order-creation race resolved: requestId={}, orderId={}",
                        request.getId(),
                        concurrentPayment.getRazorpayOrderId()
                );

                return new OrderCreationResult(
                        concurrentPayment
                                .getRazorpayOrderId(),
                        amountInSmallestUnit,
                        CURRENCY,
                        request.getId()
                                .toHexString()
                );
            }


            log.error(
                    "Unexpected duplicate-key on payment save with no "
                            + "resolvable concurrent order: requestId={}",
                    request.getId(),
                    exception
            );

            throw exception;
        }


        // =================================================
        // SAVE ORDER INFORMATION
        // =================================================

        request.setOrderId(
                dummyOrderId
        );


        request.setPaymentId(
                payment.getId()
                        .toHexString()
        );


        request.setPaymentStatus(
                "ORDER_CREATED"
        );


        request.setUpdatedAt(
                now
        );


        serviceRequestRepository.save(
                request
        );


        log.info(
                "Dummy payment order created: requestId={}, orderId={}, amount={}",
                request.getId(),
                dummyOrderId,
                amountInSmallestUnit
        );


        return new OrderCreationResult(
                dummyOrderId,
                amountInSmallestUnit,
                CURRENCY,
                request.getId()
                        .toHexString()
        );
    }


    // ====================================================
    // RESULT
    // ====================================================

    public record OrderCreationResult(
            String orderId,
            long amount,
            String currency,
            String requestId
    ) {
    }
}
