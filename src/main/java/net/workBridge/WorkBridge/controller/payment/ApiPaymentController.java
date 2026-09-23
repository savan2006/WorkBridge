package net.workBridge.WorkBridge.controller.payment;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.dto.payment.PaymentOrderResponse;
import net.workBridge.WorkBridge.dto.payment.PaymentVerificationResponse;
import net.workBridge.WorkBridge.dto.payment.DummyPaymentVerificationRequest;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.service.payment.DummyPaymentOrderService;
import net.workBridge.WorkBridge.service.payment.DummyPaymentVerificationService;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import org.bson.types.ObjectId;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
@Slf4j
public class ApiPaymentController {

    private final ServiceRequestRepository
            serviceRequestRepository;

    private final DummyPaymentOrderService
            orderCreationService;

    private final DummyPaymentVerificationService
            dummyPaymentVerificationService;


    public ApiPaymentController(
            ServiceRequestRepository serviceRequestRepository,
            DummyPaymentOrderService orderCreationService,
            DummyPaymentVerificationService dummyPaymentVerificationService
    ) {
        this.serviceRequestRepository =
                serviceRequestRepository;

        this.orderCreationService =
                orderCreationService;

        this.dummyPaymentVerificationService =
                dummyPaymentVerificationService;
    }


    // ====================================================
    // CREATE PAYMENT ORDER
    // ====================================================

    @PostMapping("/order")
    public ResponseEntity<PaymentOrderResponse>
    createOrder(
            @RequestParam String requestId,
            Authentication authentication
    ) {

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            return ResponseEntity
                    .status(
                            HttpStatus.UNAUTHORIZED
                    )
                    .body(
                            orderError(
                                    401,
                                    "Authentication is required."
                            )
                    );
        }


        if (requestId == null ||
                requestId.isBlank()) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            orderError(
                                    400,
                                    "Request ID is required."
                            )
                    );
        }


        ObjectId objectId;


        try {

            objectId =
                    new ObjectId(
                            requestId.trim()
                    );

        } catch (IllegalArgumentException exception) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            orderError(
                                    400,
                                    "Invalid request ID."
                            )
                    );
        }


        try {

            DummyPaymentOrderService
                    .OrderCreationResult result =
                    orderCreationService.createOrder(
                            objectId,
                            authentication.getName()
                    );


            log.info(
                    "Payment order created: userName={}, requestId={}, orderId={}, amount={}",
                    authentication.getName(),
                    requestId,
                    result.orderId(),
                    result.amount()
            );

            return ResponseEntity.ok(
                    new PaymentOrderResponse(
                            true,
                            200,
                            "Payment order created successfully.",
                            result.orderId(),
                            result.amount(),
                            result.currency(),
                            result.requestId()
                    )
            );

        } catch (SecurityException exception) {

            return ResponseEntity
                    .status(
                            HttpStatus.FORBIDDEN
                    )
                    .body(
                            orderError(
                                    403,
                                    "You are not allowed to pay for this request."
                            )
                    );

        } catch (IllegalArgumentException exception) {

            return ResponseEntity
                    .status(
                            HttpStatus.NOT_FOUND
                    )
                    .body(
                            orderError(
                                    404,
                                    exception.getMessage()
                            )
                    );

        } catch (IllegalStateException exception) {

            return ResponseEntity
                    .status(
                            HttpStatus.CONFLICT
                    )
                    .body(
                            orderError(
                                    409,
                                    exception.getMessage()
                            )
                    );

        } catch (Exception exception) {

            log.error(
                    "Unexpected error creating payment order: userName={}, requestId={}",
                    authentication.getName(),
                    requestId,
                    exception
            );

            return ResponseEntity
                    .status(
                            HttpStatus.INTERNAL_SERVER_ERROR
                    )
                    .body(
                            orderError(
                                    500,
                                    "Unable to create payment order."
                            )
                    );
        }
    }


    // ====================================================
    // VERIFY AND COMPLETE PAYMENT (dummy card details; there
    // is no real gateway behind this)
    // ====================================================

    @PostMapping("/verify")
    public ResponseEntity<PaymentVerificationResponse>
    verifyPayment(
            @Valid @RequestBody
            DummyPaymentVerificationRequest paymentRequest,
            Authentication authentication
    ) {

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            return ResponseEntity
                    .status(
                            HttpStatus.UNAUTHORIZED
                    )
                    .body(
                            paymentError(
                                    401,
                                    "Authentication is required."
                            )
                    );
        }


        String userName =
                authentication.getName();


        if (paymentRequest.getOrderId() == null ||
                paymentRequest
                        .getOrderId()
                        .isBlank()) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            paymentError(
                                    400,
                                    "Order ID is required."
                            )
                    );
        }


        String orderId =
                paymentRequest
                        .getOrderId()
                        .trim();


        // ------------------------------------------------
        // Find our request
        // ------------------------------------------------

        ServiceRequest request =
                serviceRequestRepository
                        .findByOrderIdAndUserName(
                                orderId,
                                userName
                        )
                        .orElse(null);


        if (request == null) {

            return ResponseEntity
                    .status(
                            HttpStatus.NOT_FOUND
                    )
                    .body(
                            paymentError(
                                    404,
                                    "Payment request not found."
                            )
                    );
        }


        // ------------------------------------------------
        // Request state
        // ------------------------------------------------

        if (request.getStatus()
                == ServiceRequestStatus.COMPLETED) {

            return ResponseEntity.ok(
                    new PaymentVerificationResponse(
                            true,
                            200,
                            "Payment was already completed.",
                            request.getRazorpayPaymentId(),
                            request.getOrderId()
                    )
            );
        }


        if (request.getStatus()
                != ServiceRequestStatus.PAYMENT_PENDING) {

            return ResponseEntity
                    .status(
                            HttpStatus.CONFLICT
                    )
                    .body(
                            paymentError(
                                    409,
                                    "This request is not waiting for payment."
                            )
                    );
        }


        // ------------------------------------------------
        // Server-side order validation
        // ------------------------------------------------

        if (request.getOrderId() == null ||
                request.getOrderId().isBlank()) {

            return ResponseEntity
                    .status(
                            HttpStatus.CONFLICT
                    )
                    .body(
                            paymentError(
                                    409,
                                    "No active payment order exists."
                            )
                    );
        }


        if (!request.getOrderId()
                .equals(
                        orderId
                )) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            paymentError(
                                    400,
                                    "Payment order does not match this request."
                            )
                    );
        }


        // ------------------------------------------------
        // Complete the (dummy) payment
        // ------------------------------------------------

        try {

            DummyPaymentVerificationService.PaymentResult result =
                    dummyPaymentVerificationService
                            .completePayment(
                                    request,
                                    paymentRequest
                                            .getCardNumber()
                            );


            return ResponseEntity.ok(
                    new PaymentVerificationResponse(
                            result.success(),
                            200,
                            "Payment completed successfully.",
                            result.paymentId(),
                            result.orderId()
                    )
            );

        } catch (IllegalStateException exception) {

            return ResponseEntity
                    .status(
                            HttpStatus.CONFLICT
                    )
                    .body(
                            paymentError(
                                    409,
                                    exception.getMessage()
                            )
                    );

        } catch (IllegalArgumentException exception) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            paymentError(
                                    400,
                                    exception.getMessage()
                            )
                    );

        } catch (Exception exception) {

            log.error(
                    "Unexpected error verifying payment: userName={}, requestId={}, orderId={}",
                    userName,
                    request.getId(),
                    orderId,
                    exception
            );

            return ResponseEntity
                    .status(
                            HttpStatus.INTERNAL_SERVER_ERROR
                    )
                    .body(
                            paymentError(
                                    500,
                                    "Unable to complete payment."
                            )
                    );
        }
    }


    // ====================================================
    // ORDER ERROR
    // ====================================================

    private PaymentOrderResponse orderError(
            int status,
            String message
    ) {

        return new PaymentOrderResponse(
                false,
                status,
                message,
                null,
                0,
                null,
                null
        );
    }


    // ====================================================
    // PAYMENT ERROR
    // ====================================================

    private PaymentVerificationResponse paymentError(
            int status,
            String message
    ) {

        return new PaymentVerificationResponse(
                false,
                status,
                message,
                null,
                null
        );
    }
}
