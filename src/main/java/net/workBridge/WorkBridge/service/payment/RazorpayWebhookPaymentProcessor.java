package net.workBridge.WorkBridge.service.payment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.razorpay.RazorpayClient;
import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.entity.payment.enums.PaymentStatus;
import net.workBridge.WorkBridge.repository.payment.PaymentRepository;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.request.UserActiveRequestLockRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import net.workBridge.WorkBridge.entity.payment.Payment;

@Service
@Slf4j
public class RazorpayWebhookPaymentProcessor {

    private final RazorpayClient razorpayClient;

    private final ObjectMapper objectMapper;

    private final ServiceRequestRepository
            serviceRequestRepository;

    private final PaymentRepository paymentRepository;

    private final WorkerRepository workerRepository;

    private final UserActiveRequestLockRepository
            userActiveRequestLockRepository;

    private final MongoTemplate mongoTemplate;

    private final net.workBridge.WorkBridge.service.admin.AuditLogService
            auditLogService;


    public RazorpayWebhookPaymentProcessor(
            RazorpayClient razorpayClient,
            ObjectMapper objectMapper,
            ServiceRequestRepository serviceRequestRepository,
            PaymentRepository paymentRepository,
            WorkerRepository workerRepository,
            UserActiveRequestLockRepository userActiveRequestLockRepository,
            MongoTemplate mongoTemplate,
            net.workBridge.WorkBridge.service.admin.AuditLogService auditLogService
    ) {
        this.razorpayClient =
                razorpayClient;

        this.objectMapper =
                objectMapper;

        this.serviceRequestRepository =
                serviceRequestRepository;

        this.paymentRepository =
                paymentRepository;

        this.workerRepository =
                workerRepository;

        this.userActiveRequestLockRepository =
                userActiveRequestLockRepository;

        this.mongoTemplate =
                mongoTemplate;

        this.auditLogService =
                auditLogService;
    }


    // ====================================================
    // PROCESS WEBHOOK
    // ====================================================

    @Transactional
    public void process(
            String eventType,
            String payload
    ) {

        if (eventType == null ||
                eventType.isBlank()) {

            throw new IllegalArgumentException(
                    "Webhook event type is missing."
            );
        }


        if (payload == null ||
                payload.isBlank()) {

            throw new IllegalArgumentException(
                    "Webhook payload is missing."
            );
        }


        JsonNode root;


        try {

            root =
                    objectMapper.readTree(
                            payload
                    );

        } catch (Exception exception) {

            throw new IllegalArgumentException(
                    "Invalid webhook JSON.",
                    exception
            );
        }


        String actualEvent =
                root.path("event")
                        .asText(
                                eventType
                        );


        switch (actualEvent) {

            case "payment.captured":

                processPaymentCaptured(
                        root
                );

                break;


            case "payment.failed":

                processPaymentFailed(
                        root
                );

                break;


            case "order.paid":

                processOrderPaid(
                        root
                );

                break;


            default:

                log.info(
                        "Ignoring unsupported Razorpay webhook event={}",
                        actualEvent
                );
        }
    }


    // ====================================================
    // PAYMENT CAPTURED
    // ====================================================

    private void processPaymentCaptured(
            JsonNode root
    ) {

        JsonNode paymentEntity =
                root.path("payload")
                        .path("payment")
                        .path("entity");


        String paymentId =
                text(
                        paymentEntity,
                        "id"
                );


        String orderId =
                text(
                        paymentEntity,
                        "order_id"
                );


        if (paymentId == null ||
                orderId == null) {

            throw new IllegalArgumentException(
                    "payment.captured payload does not contain payment/order ID."
            );
        }


        processCapturedPayment(
                paymentId,
                orderId
        );
    }


    // ====================================================
    // ORDER PAID
    // ====================================================

    private void processOrderPaid(
            JsonNode root
    ) {

        JsonNode paymentEntity =
                root.path("payload")
                        .path("payment")
                        .path("entity");


        String paymentId =
                text(
                        paymentEntity,
                        "id"
                );


        String orderId =
                text(
                        paymentEntity,
                        "order_id"
                );


        if (orderId == null) {

            orderId =
                    text(
                            root.path("payload")
                                    .path("order")
                                    .path("entity"),
                            "id"
                    );
        }


        if (paymentId == null ||
                orderId == null) {

            throw new IllegalArgumentException(
                    "order.paid payload does not contain payment/order ID."
            );
        }


        processCapturedPayment(
                paymentId,
                orderId
        );
    }


    // ====================================================
    // PAYMENT FAILED
    // ====================================================

    private void processPaymentFailed(
            JsonNode root
    ) {

        JsonNode paymentEntity =
                root.path("payload")
                        .path("payment")
                        .path("entity");


        String paymentId =
                text(
                        paymentEntity,
                        "id"
                );


        String orderId =
                text(
                        paymentEntity,
                        "order_id"
                );


        if (paymentId == null ||
                orderId == null) {

            throw new IllegalArgumentException(
                    "payment.failed payload does not contain payment/order ID."
            );
        }


        ServiceRequest request =
                serviceRequestRepository
                        .findByOrderId(
                                orderId
                        )
                        .orElse(null);


        if (request == null) {

            log.warn(
                    "Received payment.failed for unknown orderId={}",
                    orderId
            );

            return;
        }


        net.workBridge.WorkBridge.entity.payment.Payment payment =
                paymentRepository
                        .findByServiceRequestId(
                                request.getId()
                        )
                        .orElse(null);


        if (payment != null) {

            payment.setStatus(
                    PaymentStatus.FAILED
            );


            payment.setRazorpayPaymentId(
                    paymentId
            );


            payment.setRazorpayOrderId(
                    orderId
            );


            paymentRepository.save(
                    payment
            );
        }


        log.warn(
                "Razorpay reported payment.failed: requestId={}, orderId={}, paymentId={}",
                request.getId(),
                orderId,
                paymentId
        );

        auditLogService.log(
                "PAYMENT_FAILED",
                "PAYMENT",
                paymentId,
                "Razorpay reported payment failure for service request "
                        + request.getId() + " (order " + orderId + ")."
        );
    }


    // ====================================================
    // CAPTURED PAYMENT
    // ====================================================

    private void processCapturedPayment(
            String paymentId,
            String orderId
    ) {

        ServiceRequest request =
                serviceRequestRepository
                        .findByOrderId(
                                orderId
                        )
                        .orElse(null);


        if (request == null) {

            throw new IllegalStateException(
                    "No WorkBridge request exists for Razorpay order "
                            + orderId
            );
        }


        // ------------------------------------------------
        // Already completed
        // ------------------------------------------------

        if (request.getStatus()
                == ServiceRequestStatus.COMPLETED &&
                paymentId.equals(
                        request.getRazorpayPaymentId()
                )) {

            return;
        }


        // ------------------------------------------------
        // Request must be awaiting payment
        // ------------------------------------------------

        if (request.getStatus()
                != ServiceRequestStatus.PAYMENT_PENDING) {

            throw new IllegalStateException(
                    "Request is not waiting for payment."
            );
        }


        // ------------------------------------------------
        // Fetch gateway payment
        // ------------------------------------------------

        com.razorpay.Payment razorpayPayment;


        try {

            razorpayPayment =
                    razorpayClient
                            .payments
                            .fetch(
                                    paymentId
                            );

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Unable to fetch Razorpay payment.",
                    exception
            );
        }


        if (razorpayPayment == null) {

            throw new IllegalStateException(
                    "Razorpay payment was not found."
            );
        }


        // ------------------------------------------------
        // Verify gateway identity
        // ------------------------------------------------

        String gatewayPaymentId =
                value(
                        razorpayPayment,
                        "id"
                );


        String gatewayOrderId =
                value(
                        razorpayPayment,
                        "order_id"
                );


        if (!paymentId.equals(
                gatewayPaymentId
        )) {

            throw new SecurityException(
                    "Gateway payment ID mismatch."
            );
        }


        if (!orderId.equals(
                gatewayOrderId
        )) {

            throw new SecurityException(
                    "Gateway order ID mismatch."
            );
        }


        // ------------------------------------------------
        // Verify gateway status
        // ------------------------------------------------

        String gatewayStatus =
                value(
                        razorpayPayment,
                        "status"
                );


        if (!"captured".equalsIgnoreCase(
                gatewayStatus
        )) {

            throw new IllegalStateException(
                    "Razorpay payment is not captured."
            );
        }


        // ------------------------------------------------
        // Verify amount
        // ------------------------------------------------

        Object gatewayAmountValue =
                razorpayPayment.get(
                        "amount"
                );

        if (gatewayAmountValue == null) {
            throw new SecurityException(
                    "Missing amount in Razorpay payment response."
            );
        }

        long gatewayAmount;

        try {

            gatewayAmount =
                    Long.parseLong(
                            String.valueOf(
                                    gatewayAmountValue
                            )
                    );

        } catch (Exception exception) {

            throw new SecurityException(
                    "Invalid Razorpay payment amount."
            );
        }


        BigDecimal expectedAmount =
                BigDecimal
                        .valueOf(
                                request.getFinalPrice()
                        )
                        .setScale(
                                2,
                                RoundingMode.HALF_UP
                        );


        long expectedAmountInSmallestUnit =
                expectedAmount
                        .movePointRight(2)
                        .longValueExact();


        if (gatewayAmount !=
                expectedAmountInSmallestUnit) {

            throw new SecurityException(
                    "Razorpay amount does not match WorkBridge amount."
            );
        }


        // =================================================
        // ATOMIC REQUEST COMPLETION
        // =================================================

        LocalDateTime now =
                LocalDateTime.now();


        Query query =
                new Query(
                        new Criteria()
                                .andOperator(

                                        Criteria.where("_id")
                                                .is(
                                                        request.getId()
                                                ),

                                        Criteria.where("status")
                                                .is(
                                                        ServiceRequestStatus
                                                                .PAYMENT_PENDING
                                                ),

                                        Criteria.where("orderId")
                                                .is(
                                                        orderId
                                                )
                                )
                );


        Update update =
                new Update()
                        .set(
                                "paymentStatus",
                                "SUCCESS"
                        )
                        .set(
                                "razorpayPaymentId",
                                paymentId
                        )
                        .set(
                                "status",
                                ServiceRequestStatus
                                        .COMPLETED
                        )
                        .set(
                                "completedAt",
                                request.getCompletedAt() == null
                                        ? now
                                        : request.getCompletedAt()
                        )
                        .set(
                                "updatedAt",
                                now
                        );


        ServiceRequest completedRequest =
                mongoTemplate.findAndModify(
                        query,
                        update,
                        FindAndModifyOptions
                                .options()
                                .returnNew(true),
                        ServiceRequest.class
                );


        if (completedRequest == null) {

            /*
             * Another webhook or checkout verification has already
             * completed the request.
             */
            return;
        }


        auditLogService.log(
                "PAYMENT_SUCCESS",
                "PAYMENT",
                paymentId,
                "Razorpay payment confirmed via webhook for service "
                        + "request " + completedRequest.getId()
                        + " (order " + orderId + ")."
        );


        // =================================================
        // SAVE PAYMENT
        // =================================================

        net.workBridge.WorkBridge.entity.payment.Payment payment =
                paymentRepository
                        .findByServiceRequestId(
                                completedRequest.getId()
                        )
                        .orElse(null);


        if (payment == null) {

            payment =
                    new net.workBridge.WorkBridge.entity.payment.Payment();


            payment.setServiceRequestId(
                    completedRequest.getId()
            );


            payment.setCreatedAt(
                    now
            );
        }


        payment.setAmount(
                completedRequest.getFinalPrice()
        );


        payment.setPaymentMethod(
                "RAZORPAY"
        );


        payment.setTransactionId(
                paymentId
        );


        payment.setRazorpayOrderId(
                orderId
        );


        payment.setRazorpayPaymentId(
                paymentId
        );


        payment.setStatus(
                PaymentStatus.CAPTURED
        );


        payment.setPaidAt(
                now
        );


        paymentRepository.save(
                payment
        );


        // =================================================
        // WORKER
        // =================================================

        if (completedRequest
                .getAcceptedWorkerId() != null) {

            Worker worker =
                    workerRepository
                            .findById(
                                    completedRequest
                                            .getAcceptedWorkerId()
                            )
                            .orElse(null);


            if (worker != null) {

                int completedJobs =
                        worker.getCompletedJobs() == null
                                ? 0
                                : worker.getCompletedJobs();


                worker.setCompletedJobs(
                        completedJobs + 1
                );


                worker.setAvailable(
                        worker.isActive() &&
                                worker.isVerified()
                );


                worker.setUpdatedAt(
                        now
                );


                workerRepository.save(
                        worker
                );
            }
        }


        // =================================================
        // RELEASE REQUEST LOCK
        // =================================================

        userActiveRequestLockRepository
                .deleteByUserName(
                        completedRequest
                                .getUserName()
                );
    }


    // ====================================================
    // JSON TEXT
    // ====================================================

    private String text(
            JsonNode node,
            String field
    ) {

        if (node == null ||
                node.isMissingNode() ||
                node.isNull()) {

            return null;
        }


        String value =
                node.path(field)
                        .asText(
                                ""
                        );


        return value.isBlank()
                ? null
                : value;
    }


    // ====================================================
    // RAZORPAY VALUE
    // ====================================================

    private String value(
            com.razorpay.Payment payment,
            String field
    ) {

        Object value =
                payment.get(
                        field
                );


        if (value == null) {

            return null;
        }


        String text =
                value.toString();


        return text.isBlank()
                ? null
                : text;
    }
}
