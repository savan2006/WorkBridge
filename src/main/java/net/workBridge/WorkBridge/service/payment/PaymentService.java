package net.workBridge.WorkBridge.service.payment;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.entity.payment.Payment;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.entity.payment.enums.PaymentStatus;
import net.workBridge.WorkBridge.service.worker.WorkerNotificationDispatcher;
import net.workBridge.WorkBridge.service.user.UserNotificationDispatcher;
import net.workBridge.WorkBridge.service.admin.AuditLogService;
import net.workBridge.WorkBridge.repository.user.UserRepository;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.repository.payment.PaymentRepository;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.request.UserActiveRequestLockRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@Slf4j
public class PaymentService {

    @Autowired
    private PaymentRepository paymentRepository;


    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    @Autowired
    private WorkerRepository workerRepository;


    @Autowired
    private UserActiveRequestLockRepository
            userActiveRequestLockRepository;


    @Autowired
    private WorkerNotificationDispatcher workerNotificationDispatcher;

    @Autowired
    private UserNotificationDispatcher userNotificationDispatcher;

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private UserRepository userRepository;


    @Autowired
    private MongoTemplate mongoTemplate;


    // ====================================================
    // PAYMENT
    // ====================================================

    @Transactional
    public String pay(
            String requestId,
            String userName,
            Model model
    ) {

        // ------------------------------------------------
        // Validate request ID
        // ------------------------------------------------

        if (requestId == null ||
                requestId.isBlank()) {

            model.addAttribute(
                    "message",
                    "Request ID is required."
            );

            return "error";
        }


        ObjectId objectId;

        try {

            objectId =
                    new ObjectId(
                            requestId.trim()
                    );

        } catch (IllegalArgumentException exception) {

            model.addAttribute(
                    "message",
                    "Invalid request ID."
            );

            return "error";
        }


        // ------------------------------------------------
        // Validate authenticated user
        // ------------------------------------------------

        if (userName == null ||
                userName.isBlank()) {

            model.addAttribute(
                    "message",
                    "Authentication is required."
            );

            return "error";
        }


        String cleanUserName =
                userName.trim();


        // ------------------------------------------------
        // Find request
        // ------------------------------------------------

        ServiceRequest request =
                serviceRequestRepository
                        .findById(
                                objectId
                        )
                        .orElse(null);


        if (request == null) {

            model.addAttribute(
                    "message",
                    "Request not found."
            );

            return "error";
        }


        // ------------------------------------------------
        // Ownership
        // ------------------------------------------------

        if (request.getUserName() == null ||
                !request.getUserName()
                        .equals(
                                cleanUserName
                        )) {

            model.addAttribute(
                    "message",
                    "You are not allowed to pay for this request."
            );

            return "error";
        }


        // ------------------------------------------------
        // Request must be waiting for payment
        // ------------------------------------------------

        if (request.getStatus()
                != ServiceRequestStatus.PAYMENT_PENDING) {

            if (request.getStatus()
                    == ServiceRequestStatus.COMPLETED) {

                model.addAttribute(
                        "message",
                        "Payment has already been completed."
                );

            } else {

                model.addAttribute(
                        "message",
                        "Payment is not available for this request."
                );
            }

            return "error";
        }


        // ------------------------------------------------
        // Validate amount
        // ------------------------------------------------

        Double finalPrice =
                request.getFinalPrice();


        if (finalPrice == null ||
                !Double.isFinite(finalPrice) ||
                finalPrice <= 0.0) {

            model.addAttribute(
                    "message",
                    "Invalid payment amount."
            );

            return "error";
        }


        // ------------------------------------------------
        // Existing payment
        // ------------------------------------------------

        Payment existingPayment =
                paymentRepository
                        .findByServiceRequestId(
                                request.getId()
                        )
                        .orElse(null);


        if (existingPayment != null) {

            if ("SUCCESS".equalsIgnoreCase(
                    existingPayment.getStatus().getValue()
            )) {

                model.addAttribute(
                        "message",
                        "Payment has already been completed."
                );

            } else {

                model.addAttribute(
                        "message",
                        "A payment is already being processed."
                );
            }

            return "error";
        }


        LocalDateTime now =
                LocalDateTime.now();


        // =================================================
        // CURRENTLY SIMULATED PAYMENT
        // =================================================

        Payment payment =
                new Payment();


        payment.setServiceRequestId(
                request.getId()
        );


        payment.setAmount(
                finalPrice
        );


        payment.setPaymentMethod(
                "ONLINE"
        );


        payment.setTransactionId(
                UUID.randomUUID()
                        .toString()
        );


        /*
         * This remains the current simulated payment.
         *
         * Real Razorpay order creation, callback verification
         * and webhook handling will be introduced as one
         * coordinated payment-gateway batch.
         */
        payment.setStatus(
               PaymentStatus.CAPTURED
        );


        payment.setPaidAt(
                now
        );


        // =================================================
        // SAVE PAYMENT
        // =================================================

        try {

            paymentRepository.save(
                    payment
            );

            auditLogService.log(
                    "PAYMENT_SUCCESS",
                    "PAYMENT",
                    payment.getTransactionId(),
                    "Payment of " + finalPrice
                            + " recorded for service request "
                            + request.getId() + "."
            );

        } catch (DuplicateKeyException exception) {

            model.addAttribute(
                    "message",
                    "Payment has already been processed."
            );

            return "error";
        }


        // =================================================
        // ATOMIC REQUEST TRANSITION
        // =================================================

        Query requestQuery =
                new Query(
                        new Criteria()
                                .andOperator(

                                        Criteria.where("_id")
                                                .is(
                                                        objectId
                                                ),

                                        Criteria.where("userName")
                                                .is(
                                                        cleanUserName
                                                ),

                                        Criteria.where("status")
                                                .is(
                                                        ServiceRequestStatus
                                                                .PAYMENT_PENDING
                                                )
                                )
                );


        Update requestUpdate =
                new Update()
                        .set(
                                "paymentId",
                                payment.getId()
                                        .toHexString()
                        )
                        .set(
                                "paymentStatus",
                                "SUCCESS"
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
                        requestQuery,
                        requestUpdate,
                        FindAndModifyOptions
                                .options()
                                .returnNew(true),
                        ServiceRequest.class
                );


        if (completedRequest == null) {

            /*
             * The payment record was already inserted, but the
             * corresponding request transition was no longer
             * possible.
             *
             * Remove the simulated payment so we do not leave a
             * successful payment record attached to a request
             * that did not transition.
             */
            try {

                paymentRepository.deleteById(
                        payment.getId()
                );

            } catch (Exception deleteException) {

                log.error(
                        "Payment record cleanup failed after request transition conflict. paymentId={}, requestId={}",
                        payment.getId(),
                        objectId,
                        deleteException
                );
            }


            model.addAttribute(
                    "message",
                    "Payment could not be completed because the request was already processed."
            );

            return "error";
        }


        // =================================================
        // WORKER UPDATE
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
        // RELEASE USER ACTIVE REQUEST LOCK
        // =================================================

        userActiveRequestLockRepository
                .deleteByUserName(
                        completedRequest.getUserName()
                );


        // =================================================
        // WORKER PAYMENT NOTIFICATION
        // =================================================

        // Fire-and-forget: payment/request state has already
        // succeeded, and nothing downstream waits on this.
        workerNotificationDispatcher.notifyPaymentSuccess(
                worker,
                completedRequest
        );


        // =================================================
        // USER RATING NUDGE
        // =================================================

        /*
         * Payment is the natural end of the job lifecycle from the
         * user's side, so this is the right moment to nudge them to
         * rate the worker — a short SMS ping rather than another
         * email, since this is a "quick, optional favor" ask, not
         * something with real content to convey.
         */
        User completedRequestUser =
                userRepository.findByUserName(
                        completedRequest.getUserName()
                );

        userNotificationDispatcher.notifyRatingNudge(
                completedRequestUser
        );


        // =================================================
        // RATING PAGE
        // =================================================

        model.addAttribute(
                "requestId",
                completedRequest
                        .getId()
                        .toHexString()
        );


        model.addAttribute(
                "serviceName",
                completedRequest
                        .getServiceName()
        );


        model.addAttribute(
                "amount",
                completedRequest
                        .getFinalPrice()
        );


        return "rating";
    }
}
