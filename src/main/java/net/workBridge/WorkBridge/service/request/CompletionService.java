package net.workBridge.WorkBridge.service.request;

import net.workBridge.WorkBridge.entity.request.CompletionConfirmation;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.service.worker.WorkerNotificationDispatcher;
import net.workBridge.WorkBridge.repository.request.CompletionConfirmationRepository;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;

import java.time.LocalDateTime;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class CompletionService {

    private static final long TOKEN_VALID_HOURS = 24;


    @Autowired
    private ServiceRequestRepository
            serviceRequestRepository;


    @Autowired
    private WorkerNotificationDispatcher
            workerNotificationDispatcher;


    @Autowired
    private WorkerRepository
            workerRepository;


    @Autowired
    private CompletionConfirmationRepository
            completionConfirmationRepository;


    @Autowired
    private MongoTemplate
            mongoTemplate;


    // ====================================================
    // SHOW CONFIRMATION
    // ====================================================

    public String showConfirmation(
            String token,
            Model model
    ) {

        if (token == null ||
                token.isBlank()) {

            model.addAttribute(
                    "message",
                    "Invalid completion link."
            );

            return "error";
        }


        String cleanToken =
                token.trim();


        LocalDateTime now =
                LocalDateTime.now();


        CompletionConfirmation confirmation =
                completionConfirmationRepository
                        .findByToken(
                                cleanToken
                        )
                        .orElse(null);


        if (confirmation == null) {

            model.addAttribute(
                    "message",
                    "This completion link is invalid."
            );

            return "error";
        }


        if (confirmation.isUsed()) {

            model.addAttribute(
                    "message",
                    "This completion link has already been used."
            );

            return "error";
        }


        if (confirmation.getExpiresAt() == null ||
                !confirmation.getExpiresAt()
                        .isAfter(now)) {

            model.addAttribute(
                    "message",
                    "This completion link has expired."
            );

            return "error";
        }


        ServiceRequest request =
                serviceRequestRepository
                        .findById(
                                confirmation
                                        .getServiceRequestId()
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
        // Owner validation
        // ------------------------------------------------

        if (request.getUserName() == null ||
                confirmation.getUserName() == null ||
                !request.getUserName()
                        .equals(
                                confirmation.getUserName()
                        )) {

            model.addAttribute(
                    "message",
                    "Invalid completion confirmation."
            );

            return "error";
        }


        // ------------------------------------------------
        // Status validation
        // ------------------------------------------------

        if (request.getStatus()
                != ServiceRequestStatus.WORKER_COMPLETED) {

            model.addAttribute(
                    "message",
                    "This request is no longer waiting for completion confirmation."
            );

            return "error";
        }


        if (request.getAcceptedWorkerId() == null) {

            model.addAttribute(
                    "message",
                    "Assigned worker information is missing."
            );

            return "error";
        }


        model.addAttribute(
                "token",
                cleanToken
        );


        model.addAttribute(
                "serviceName",
                request.getServiceName()
        );


        model.addAttribute(
                "description",
                request.getDescription()
        );


        return "completionConfirmation";
    }


    // ====================================================
    // CONFIRM COMPLETION
    // ====================================================

    @Transactional
    public String confirmCompletion(
            String token,
            Model model
    ) {

        CompletionConfirmation confirmation =
                consumeToken(
                        token,
                        model
                );


        if (confirmation == null) {

            return "error";
        }


        ServiceRequest request =
                serviceRequestRepository
                        .findById(
                                confirmation
                                        .getServiceRequestId()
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
        // Owner validation
        // ------------------------------------------------

        if (request.getUserName() == null ||
                confirmation.getUserName() == null ||
                !request.getUserName()
                        .equals(
                                confirmation.getUserName()
                        )) {

            model.addAttribute(
                    "message",
                    "Invalid completion confirmation."
            );

            return "error";
        }


        // ------------------------------------------------
        // Worker validation
        // ------------------------------------------------

        if (request.getAcceptedWorkerId() == null) {

            model.addAttribute(
                    "message",
                    "Assigned worker information is missing."
            );

            return "error";
        }


        Worker worker =
                workerRepository
                        .findById(
                                request.getAcceptedWorkerId()
                        )
                        .orElse(null);


        if (worker == null) {

            model.addAttribute(
                    "message",
                    "Assigned worker not found."
            );

            return "error";
        }


        LocalDateTime now =
                LocalDateTime.now();


        // =================================================
        // ATOMIC STATE TRANSITION
        // =================================================

        Query query =
                new Query(
                        new Criteria()
                                .andOperator(

                                        Criteria.where("_id")
                                                .is(
                                                        request.getId()
                                                ),

                                        Criteria.where("userName")
                                                .is(
                                                        confirmation
                                                                .getUserName()
                                                ),

                                        Criteria.where("status")
                                                .is(
                                                        ServiceRequestStatus
                                                                .WORKER_COMPLETED
                                                )
                                )
                );


        Update update =
                new Update()
                        .set(
                                "status",
                                ServiceRequestStatus
                                        .PAYMENT_PENDING
                        )
                        .set(
                                "updatedAt",
                                now
                        );


        ServiceRequest updatedRequest =
                mongoTemplate.findAndModify(
                        query,
                        update,
                        FindAndModifyOptions
                                .options()
                                .returnNew(true),
                        ServiceRequest.class
                );


        if (updatedRequest == null) {

            model.addAttribute(
                    "message",
                    "This request was already processed."
            );

            return "error";
        }


        log.info(
                "Completion confirmed for service request {}, moving to payment",
                updatedRequest.getId()
        );


        /*
         * Redirect (not a direct view render) into
         * PaymentController#checkout, which creates the actual
         * dummy payment order before showing the payment page. This is a
         * POST-redirect-GET: refreshing this confirmation page never
         * re-triggers completion logic, and landing back on
         * /payment/checkout is safe to repeat (it reuses the existing
         * order rather than creating a new one each time).
         */
        return "redirect:/payment/checkout?requestId="
                + updatedRequest.getId().toHexString();
    }


    // ====================================================
    // REJECT COMPLETION
    // ====================================================

    @Transactional
    public String rejectCompletion(
            String token,
            Model model
    ) {

        CompletionConfirmation confirmation =
                consumeToken(
                        token,
                        model
                );


        if (confirmation == null) {

            return "error";
        }


        ServiceRequest request =
                serviceRequestRepository
                        .findById(
                                confirmation
                                        .getServiceRequestId()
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
        // Owner validation
        // ------------------------------------------------

        if (request.getUserName() == null ||
                confirmation.getUserName() == null ||
                !request.getUserName()
                        .equals(
                                confirmation.getUserName()
                        )) {

            model.addAttribute(
                    "message",
                    "Invalid completion confirmation."
            );

            return "error";
        }


        // ------------------------------------------------
        // Worker validation
        // ------------------------------------------------

        if (request.getAcceptedWorkerId() == null) {

            model.addAttribute(
                    "message",
                    "Assigned worker information is missing."
            );

            return "error";
        }


        Worker worker =
                workerRepository
                        .findById(
                                request.getAcceptedWorkerId()
                        )
                        .orElse(null);


        if (worker == null) {

            model.addAttribute(
                    "message",
                    "Assigned worker not found."
            );

            return "error";
        }


        LocalDateTime now =
                LocalDateTime.now();


        // =================================================
        // ATOMIC STATE TRANSITION
        // =================================================

        Query query =
                new Query(
                        new Criteria()
                                .andOperator(

                                        Criteria.where("_id")
                                                .is(
                                                        request.getId()
                                                ),

                                        Criteria.where("userName")
                                                .is(
                                                        confirmation
                                                                .getUserName()
                                                ),

                                        Criteria.where("status")
                                                .is(
                                                        ServiceRequestStatus
                                                                .WORKER_COMPLETED
                                                )
                                )
                );


        Update update =
                new Update()
                        .set(
                                "status",
                                ServiceRequestStatus
                                        .WORK_STARTED
                        )
                        .set(
                                "updatedAt",
                                now
                        );


        ServiceRequest updatedRequest =
                mongoTemplate.findAndModify(
                        query,
                        update,
                        FindAndModifyOptions
                                .options()
                                .returnNew(true),
                        ServiceRequest.class
                );


        if (updatedRequest == null) {

            model.addAttribute(
                    "message",
                    "This request was already processed."
            );

            return "error";
        }


        Worker rejectingCustomerWorker =
                workerRepository
                        .findById(
                                updatedRequest.getAcceptedWorkerId()
                        )
                        .orElse(null);

        workerNotificationDispatcher.notifyWorkRejected(
                rejectingCustomerWorker,
                updatedRequest
        );


        log.warn(
                "Completion REJECTED by customer for service request {} - work continues",
                updatedRequest.getId()
        );


        model.addAttribute(
                "message",
                "The worker has been informed. Work can continue."
        );


        return "workRejected";
    }


    // ====================================================
    // CONSUME TOKEN ATOMICALLY
    // ====================================================

    private CompletionConfirmation consumeToken(
            String token,
            Model model
    ) {

        if (token == null ||
                token.isBlank()) {

            model.addAttribute(
                    "message",
                    "Invalid completion link."
            );

            return null;
        }


        LocalDateTime now =
                LocalDateTime.now();


        Query query =
                new Query(
                        new Criteria()
                                .andOperator(

                                        Criteria.where("token")
                                                .is(
                                                        token.trim()
                                                ),

                                        Criteria.where("used")
                                                .is(false),

                                        Criteria.where("expiresAt")
                                                .gt(now)
                                )
                );


        Update update =
                new Update()
                        .set(
                                "used",
                                true
                        )
                        .set(
                                "usedAt",
                                now
                        );


        CompletionConfirmation confirmation =
                mongoTemplate.findAndModify(
                        query,
                        update,
                        FindAndModifyOptions
                                .options()
                                .returnNew(true),
                        CompletionConfirmation.class
                );


        if (confirmation == null) {

            model.addAttribute(
                    "message",
                    "This completion link is invalid, expired, or already used."
            );

            return null;
        }


        return confirmation;
    }


    // ====================================================
    // INVALIDATE TOKENS
    // ====================================================

    public void invalidateTokens(
            ObjectId requestId
    ) {

        if (requestId == null) {

            return;
        }


        List<CompletionConfirmation> confirmations =
                completionConfirmationRepository
                        .findByServiceRequestIdAndUsedFalse(
                                requestId
                        );


        LocalDateTime now =
                LocalDateTime.now();


        for (CompletionConfirmation confirmation :
                confirmations) {

            confirmation.setUsed(
                    true
            );


            confirmation.setUsedAt(
                    now
            );


            completionConfirmationRepository.save(
                    confirmation
            );
        }
    }
}
