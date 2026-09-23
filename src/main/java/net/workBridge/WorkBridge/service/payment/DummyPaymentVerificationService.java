package net.workBridge.WorkBridge.service.payment;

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
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/*
 * Provides the local dummy payment-verification flow. There is no
 * real gateway to call out to anymore, so the signature check and
 * the "fetch the payment back from the gateway and cross-check
 * id/order/status/amount" steps (previously steps 1-6) are gone.
 * Whatever dummy card details the user typed in are accepted as-is
 * and the payment always succeeds — that's the whole point of the
 * dummy checkout. Everything after that (idempotency, the atomic
 * request transition, the payment record, worker stats, releasing
 * the active-request lock) is unchanged, so the rest of the app
 * behaves exactly like it did with a real gateway behind it.
 */
@Service
@Slf4j
public class DummyPaymentVerificationService {

    private final PaymentRepository paymentRepository;

    private final ServiceRequestRepository
            serviceRequestRepository;

    private final WorkerRepository workerRepository;

    private final UserActiveRequestLockRepository
            userActiveRequestLockRepository;

    private final MongoTemplate mongoTemplate;

    private final AuditLogService auditLogService;


    public DummyPaymentVerificationService(
            PaymentRepository paymentRepository,
            ServiceRequestRepository serviceRequestRepository,
            WorkerRepository workerRepository,
            UserActiveRequestLockRepository userActiveRequestLockRepository,
            MongoTemplate mongoTemplate,
            AuditLogService auditLogService
    ) {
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
    // COMPLETE DUMMY PAYMENT
    // ====================================================

    /*
     * cardHolderName/cardNumber/expiryMonth/expiryYear/cvv are never
     * charged against anything real and are not persisted — they
     * only exist so the checkout page has something to submit. Only
     * the last 4 digits of the card number are kept, for the same
     * "looks like a receipt" reason a real gateway would show them.
     */
    @Transactional
    public PaymentResult completePayment(
            ServiceRequest request,
            String cardNumber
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


        String dummyPaymentId =
                "dummy_pay_" +
                        UUID.randomUUID()
                                .toString()
                                .replace(
                                        "-",
                                        ""
                                );


        String cardLastFour =
                cardNumber == null ||
                        cardNumber.isBlank()
                        ? "----"
                        : cardNumber
                        .replaceAll(
                                "\\s+",
                                ""
                        )
                        .replaceAll(
                                ".*(?=.{4}$)",
                                ""
                        );


        // =================================================
        // 1. IDEMPOTENCY
        // =================================================

        Payment existingPayment =
                paymentRepository
                        .findByServiceRequestId(
                                request.getId()
                        )
                        .orElse(null);


        if (existingPayment != null &&
                existingPayment.getStatus()
                        == PaymentStatus.CAPTURED) {

            return new PaymentResult(
                    true,
                    existingPayment
                            .getRazorpayPaymentId(),
                    existingPayment
                            .getRazorpayOrderId()
            );
        }


        // =================================================
        // 2. ATOMIC REQUEST TRANSITION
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
                dummyPaymentId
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
                            == ServiceRequestStatus.COMPLETED) {

                return new PaymentResult(
                        true,
                        currentRequest
                                .getRazorpayPaymentId(),
                        currentRequest
                                .getOrderId()
                );
            }


            throw new IllegalStateException(
                    "Payment request has already been processed."
            );
        }


        // =================================================
        // 3. SAVE PAYMENT RECORD
        // =================================================

        Payment payment =
                existingPayment;


        if (payment == null) {

            payment =
                    new Payment();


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
                "DUMMY (card ending " + cardLastFour + ")"
        );


        payment.setTransactionId(
                dummyPaymentId
        );


        payment.setRazorpayOrderId(
                completedRequest
                        .getOrderId()
        );


        payment.setRazorpayPaymentId(
                dummyPaymentId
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

            throw new IllegalStateException(
                    "Unable to save payment record.",
                    exception
            );
        }


        // =================================================
        // 4. UPDATE WORKER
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
        // 5. RELEASE ACTIVE REQUEST LOCK
        // =================================================

        userActiveRequestLockRepository
                .deleteByUserName(
                        completedRequest
                                .getUserName()
                );


        auditLogService.log(
                "PAYMENT_SUCCESS",
                "PAYMENT",
                dummyPaymentId,
                "Dummy payment completed for service "
                        + "request " + completedRequest.getId()
                        + " (order " + completedRequest.getOrderId() + ")."
        );

        log.info(
                "Dummy payment completed: requestId={}, orderId={}, paymentId={}",
                completedRequest.getId(),
                completedRequest.getOrderId(),
                dummyPaymentId
        );


        return new PaymentResult(
                true,
                dummyPaymentId,
                completedRequest
                        .getOrderId()
        );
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
