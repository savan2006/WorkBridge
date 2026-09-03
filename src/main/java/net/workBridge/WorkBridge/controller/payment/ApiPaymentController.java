package net.workBridge.WorkBridge.controller.payment;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.dto.payment.PaymentOrderResponse;
import net.workBridge.WorkBridge.dto.payment.PaymentVerificationResponse;
import net.workBridge.WorkBridge.dto.payment.RazorpayPaymentVerificationRequest;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.service.payment.RazorpayOrderCreationService;
import net.workBridge.WorkBridge.service.payment.RazorpayPaymentService;
import net.workBridge.WorkBridge.service.payment.RazorpayPaymentVerificationService;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import org.bson.types.ObjectId;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import net.workBridge.WorkBridge.entity.payment.Payment;

@RestController
@RequestMapping("/api/v1/payments")
@Slf4j
public class ApiPaymentController {

    private final ServiceRequestRepository
            serviceRequestRepository;

    private final RazorpayOrderCreationService
            orderCreationService;

    private final RazorpayPaymentVerificationService
            verificationService;

    private final RazorpayPaymentService
            razorpayPaymentService;


    public ApiPaymentController(
            ServiceRequestRepository serviceRequestRepository,
            RazorpayOrderCreationService orderCreationService,
            RazorpayPaymentVerificationService verificationService,
            RazorpayPaymentService razorpayPaymentService
    ) {
        this.serviceRequestRepository =
                serviceRequestRepository;

        this.orderCreationService =
                orderCreationService;

        this.verificationService =
                verificationService;

        this.razorpayPaymentService =
                razorpayPaymentService;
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

            RazorpayOrderCreationService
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
                            orderCreationService.getKeyId(),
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
    // VERIFY AND COMPLETE PAYMENT
    // ====================================================

    @PostMapping("/verify")
    public ResponseEntity<PaymentVerificationResponse>
    verifyPayment(
            @Valid @RequestBody
            RazorpayPaymentVerificationRequest paymentRequest,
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


        if (paymentRequest.getRazorpayOrderId() == null ||
                paymentRequest
                        .getRazorpayOrderId()
                        .isBlank()) {

            return ResponseEntity
                    .badRequest()
                    .body(
                            paymentError(
                                    400,
                                    "Razorpay order ID is required."
                            )
                    );
        }


        String razorpayOrderId =
                paymentRequest
                        .getRazorpayOrderId()
                        .trim();


        // ------------------------------------------------
        // Find our request
        // ------------------------------------------------

        ServiceRequest request =
                serviceRequestRepository
                        .findByOrderIdAndUserName(
                                razorpayOrderId,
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
                == ServiceRequestStatus.COMPLETED &&
                paymentRequest.getRazorpayPaymentId() != null &&
                paymentRequest
                        .getRazorpayPaymentId()
                        .equals(
                                request.getRazorpayPaymentId()
                        )) {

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
                        razorpayOrderId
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
        // Verify signature first
        // ------------------------------------------------

        boolean signatureValid =
                verificationService
                        .verifyPaymentSignature(
                                request.getOrderId(),
                                paymentRequest
                                        .getRazorpayPaymentId(),
                                paymentRequest
                                        .getRazorpaySignature()
                        );


        if (!signatureValid) {

            log.warn(
                    "Payment verify rejected at API boundary (signature invalid): "
                            + "userName={}, requestId={}, orderId={}",
                    userName,
                    request.getId(),
                    razorpayOrderId
            );

            return ResponseEntity
                    .status(
                            HttpStatus.BAD_REQUEST
                    )
                    .body(
                            paymentError(
                                    400,
                                    "Payment verification failed."
                            )
                    );
        }


        // ------------------------------------------------
        // Verify payment + complete
        // ------------------------------------------------

        try {

            RazorpayPaymentService.PaymentResult result =
                    razorpayPaymentService
                            .verifyAndComplete(
                                    request,
                                    paymentRequest
                                            .getRazorpayPaymentId(),
                                    paymentRequest
                                            .getRazorpaySignature()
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

        } catch (SecurityException exception) {

            return ResponseEntity
                    .status(
                            HttpStatus.BAD_REQUEST
                    )
                    .body(
                            paymentError(
                                    400,
                                    "Payment verification failed."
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
                    razorpayOrderId,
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
