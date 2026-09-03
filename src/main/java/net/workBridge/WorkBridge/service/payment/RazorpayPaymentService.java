package net.workBridge.WorkBridge.service.payment;

import com.razorpay.RazorpayClient;
import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.service.admin.AuditLogService;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.entity.payment.enums.PaymentStatus;
import net.workBridge.WorkBridge.repository.payment.PaymentRepository;
import net.workBridge.WorkBridge.entity.payment.Payment;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.request.UserActiveRequestLockRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.bson.types.ObjectId;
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

@Service
@Slf4j
public class RazorpayPaymentService {

    private final RazorpayClient razorpayClient;

    private final RazorpayPaymentVerificationService
            verificationService;

    private final PaymentRepository paymentRepository;

    private final ServiceRequestRepository
            serviceRequestRepository;

    private final WorkerRepository workerRepository;

    private final UserActiveRequestLockRepository
            userActiveRequestLockRepository;

    private final MongoTemplate mongoTemplate;

    private final AuditLogService auditLogService;


    public RazorpayPaymentService(
            RazorpayClient razorpayClient,
            RazorpayPaymentVerificationService verificationService,
            PaymentRepository paymentRepository,
            ServiceRequestRepository serviceRequestRepository,
            WorkerRepository workerRepository,
            UserActiveRequestLockRepository userActiveRequestLockRepository,
            MongoTemplate mongoTemplate,
            AuditLogService auditLogService
    ) {
        this.razorpayClient =
                razorpayClient;

        this.verificationService =
                verificationService;

        this.paymentRepository =
                paymentRepository;

        this.serviceRequestRepository =
                serviceRequestRepository;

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
    // VERIFY AND COMPLETE PAYMENT
    // ====================================================

    @Transactional
    public PaymentResult verifyAndComplete(
            ServiceRequest request,
            String paymentId,
            String signature
    ) {

        if (request == null) {

            throw new IllegalArgumentException(
                    "Payment request is required."
            );
        }


        if (request.getId() == null) {

            throw new IllegalArgumentException(
                    "Service request ID is required."
            );
        }


        if (request.getOrderId() == null ||
                request.getOrderId().isBlank()) {

            throw new IllegalStateException(
                    "Payment order does not exist."
            );
        }


        if (paymentId == null ||
                paymentId.isBlank()) {

            throw new IllegalArgumentException(
                    "Razorpay payment ID is required."
            );
        }


        if (signature == null ||
                signature.isBlank()) {

            throw new IllegalArgumentException(
                    "Razorpay signature is required."
            );
        }


        String cleanPaymentId =
                paymentId.trim();


        String cleanSignature =
                signature.trim();


        // =================================================
        // 1. VERIFY CHECKOUT SIGNATURE
        // =================================================

        boolean signatureValid =
                verificationService
                        .verifyPaymentSignature(
                                request.getOrderId(),
                                cleanPaymentId,
                                cleanSignature
                        );


        if (!signatureValid) {

            log.warn(
                    "Razorpay signature verification FAILED: requestId={}, orderId={}, paymentId={}",
                    request.getId(),
                    request.getOrderId(),
                    cleanPaymentId
            );

            throw new SecurityException(
                    "Payment signature verification failed."
            );
        }


        // =================================================
        // 2. FETCH PAYMENT FROM RAZORPAY
        // =================================================

        com.razorpay.Payment razorpayPayment;


        try {

            razorpayPayment =
                    razorpayClient
                            .payments
                            .fetch(
                                    cleanPaymentId
                            );

        } catch (Exception exception) {

            log.error(
                    "Failed to fetch payment from Razorpay gateway: requestId={}, paymentId={}",
                    request.getId(),
                    cleanPaymentId,
                    exception
            );

            throw new IllegalStateException(
                    "Unable to verify payment with payment gateway.",
                    exception
            );
        }


        if (razorpayPayment == null) {

            throw new IllegalStateException(
                    "Payment was not found at the payment gateway."
            );
        }


        // =================================================
        // 3. VERIFY PAYMENT ID
        // =================================================

        String gatewayPaymentId =
                getString(
                        razorpayPayment,
                        "id"
                );


        if (gatewayPaymentId == null ||
                !cleanPaymentId.equals(
                        gatewayPaymentId
                )) {

            throw new SecurityException(
                    "Gateway payment ID does not match."
            );
        }


        // =================================================
        // 4. VERIFY ORDER ID
        // =================================================

        String gatewayOrderId =
                getString(
                        razorpayPayment,
                        "order_id"
                );


        if (gatewayOrderId == null ||
                !request.getOrderId()
                        .equals(
                                gatewayOrderId
                        )) {

            throw new SecurityException(
                    "Gateway order does not match this request."
            );
        }


        // =================================================
        // 5. VERIFY STATUS
        // =================================================

        String gatewayStatus =
                getString(
                        razorpayPayment,
                        "status"
                );


        if (gatewayStatus == null ||
                !"captured".equalsIgnoreCase(
                        gatewayStatus
                )) {

            throw new IllegalStateException(
                    "Payment has not been captured."
            );
        }


        // =================================================
        // 6. VERIFY AMOUNT
        // =================================================

        Object gatewayAmountValue =
                razorpayPayment.get(
                        "amount"
                );


        if (gatewayAmountValue == null) {

            throw new SecurityException(
                    "Gateway payment amount is missing."
            );
        }


        long gatewayAmount;


        try {

            gatewayAmount =
                    Long.parseLong(
                            gatewayAmountValue
                                    .toString()
                    );

        } catch (NumberFormatException exception) {

            throw new SecurityException(
                    "Invalid gateway payment amount."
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
                    "Gateway payment amount does not match the server amount."
            );
        }


        // =================================================
        // 7. IDEMPOTENCY
        // =================================================

        net.workBridge.WorkBridge.entity.payment.Payment
                existingPayment =
                paymentRepository
                        .findByServiceRequestId(
                                request.getId()
                        )
                        .orElse(null);


        if (existingPayment != null &&
                "SUCCESS".equalsIgnoreCase(
                        existingPayment.getStatus().getValue()
                )) {

            return new PaymentResult(
                    true,
                    existingPayment
                            .getRazorpayPaymentId(),
                    existingPayment
                            .getRazorpayOrderId()
            );
        }


        // =================================================
        // 8. PREVENT PAYMENT-ID REUSE
        // =================================================

        boolean paymentAlreadyUsed =
                paymentRepository
                        .existsByRazorpayPaymentId(
                                cleanPaymentId
                        );


        if (paymentAlreadyUsed) {

            throw new IllegalStateException(
                    "This gateway payment has already been processed."
            );
        }


        // =================================================
        // 9. ATOMIC REQUEST TRANSITION
        // =================================================

        LocalDateTime now =
                LocalDateTime.now();


        Query requestQuery =
                new Query();


        requestQuery.addCriteria(
                new Criteria()
                        .andOperator(

                                Criteria.where("_id")
                                        .is(
                                                request.getId()
                                        ),

                                Criteria.where("userName")
                                        .is(
                                                request.getUserName()
                                        ),

                                Criteria.where("status")
                                        .is(
                                                ServiceRequestStatus
                                                        .PAYMENT_PENDING
                                        ),

                                Criteria.where("orderId")
                                        .is(
                                                request.getOrderId()
                                        )
                        )
        );


        Update requestUpdate =
                new Update();


        requestUpdate.set(
                "paymentStatus",
                "SUCCESS"
        );


        requestUpdate.set(
                "razorpayPaymentId",
                cleanPaymentId
        );


        requestUpdate.set(
                "razorpaySignature",
                cleanSignature
        );


        requestUpdate.set(
                "status",
                ServiceRequestStatus.COMPLETED
        );


        requestUpdate.set(
                "updatedAt",
                now
        );


        requestUpdate.set(
                "completedAt",
                request.getCompletedAt() == null
                        ? now
                        : request.getCompletedAt()
        );


        ServiceRequest completedRequest =
                mongoTemplate.findAndModify(
                        requestQuery,
                        requestUpdate,
                        FindAndModifyOptions
                                .options()
                                .returnNew(true),
                        ServiceRequest.class
                );


        if (completedRequest == null) {

            /*
             * Another request already completed the service.
             *
             * Do not create another successful payment record.
             */
            ServiceRequest currentRequest =
                    serviceRequestRepository
                            .findById(
                                    request.getId()
                            )
                            .orElse(null);


            if (currentRequest != null &&
                    currentRequest.getStatus()
                            == ServiceRequestStatus.COMPLETED &&
                    cleanPaymentId.equals(
                            currentRequest
                                    .getRazorpayPaymentId()
                    )) {

                return new PaymentResult(
                        true,
                        cleanPaymentId,
                        currentRequest
                                .getOrderId()
                );
            }


            throw new IllegalStateException(
                    "Payment request has already been processed."
            );
        }


        // =================================================
        // 10. SAVE PAYMENT RECORD
        // =================================================

        net.workBridge.WorkBridge.entity.payment.Payment
                payment =
                existingPayment;


        if (payment == null) {

            payment =
                    new net.workBridge.WorkBridge.entity.payment.Payment();


            payment.setServiceRequestId(
                    completedRequest
                            .getId()
            );


            payment.setCreatedAt(
                    now
            );
        }


        payment.setAmount(
                completedRequest
                        .getFinalPrice()
        );


        payment.setPaymentMethod(
                "RAZORPAY"
        );


        payment.setTransactionId(
                cleanPaymentId
        );


        payment.setRazorpayOrderId(
                completedRequest
                        .getOrderId()
        );


        payment.setRazorpayPaymentId(
                cleanPaymentId
        );


        payment.setRazorpaySignature(
                cleanSignature
        );


        payment.setStatus(
                PaymentStatus.CAPTURED
        );


        payment.setPaidAt(
                now
        );


        try {

            paymentRepository.save(
                    payment
            );

        } catch (Exception exception) {

            /*
             * Do not silently convert a successful payment into
             * an unrelated error after the request has already
             * transitioned.
             *
             * MongoDB transactions should roll this operation back
             * when the application is connected to the supported
             * transactional Atlas deployment.
             */
            throw new IllegalStateException(
                    "Unable to save payment record.",
                    exception
            );
        }


        // =================================================
        // 11. UPDATE WORKER
        // =================================================

        Worker worker = null;


        if (completedRequest
                .getAcceptedWorkerId() != null) {

            worker =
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
        // 12. RELEASE ACTIVE REQUEST LOCK
        // =================================================

        userActiveRequestLockRepository
                .deleteByUserName(
                        completedRequest
                                .getUserName()
                );


        auditLogService.log(
                "PAYMENT_SUCCESS",
                "PAYMENT",
                cleanPaymentId,
                "Razorpay payment verified via checkout for service "
                        + "request " + completedRequest.getId()
                        + " (order " + completedRequest.getOrderId() + ")."
        );

        log.info(
                "Payment verified and completed: requestId={}, orderId={}, paymentId={}",
                completedRequest.getId(),
                completedRequest.getOrderId(),
                cleanPaymentId
        );


        return new PaymentResult(
                true,
                cleanPaymentId,
                completedRequest
                        .getOrderId()
        );
    }


    // ====================================================
    // READ JSON VALUE
    // ====================================================

    private String getString(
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


        if (text.isBlank()) {

            return null;
        }


        return text;
    }


    // ====================================================
    // RESULT
    // ====================================================

    public record PaymentResult(
            boolean success,
            String paymentId,
            String orderId
    ) {
    }
}
