package net.workBridge.WorkBridge.service.user;

import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.service.worker.WorkerNotificationDispatcher;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.request.UserActiveRequestLockRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import net.workBridge.WorkBridge.service.request.ServiceRequestService;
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

@Service
public class UserQuotationService {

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
    private ServiceRequestService
            serviceRequestService;


    @Autowired
    private UserActiveRequestLockRepository
            userActiveRequestLockRepository;


    @Autowired
    private MongoTemplate
            mongoTemplate;


    // ====================================================
    // SHOW QUOTATION CONFIRMATION
    // ====================================================

    public String showQuotationConfirmation(
            String requestId,
            String userName,
            String action,
            Model model
    ) {

        if (requestId == null ||
                requestId.isBlank()) {

            model.addAttribute(
                    "message",
                    "Request ID is required."
            );

            return "error";
        }


        if (userName == null ||
                userName.isBlank()) {

            model.addAttribute(
                    "message",
                    "Please login to continue."
            );

            return "error";
        }


        if (!"accept".equals(action) &&
                !"reject".equals(action)) {

            model.addAttribute(
                    "message",
                    "Invalid quotation action."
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
                        .equals(userName)) {

            model.addAttribute(
                    "message",
                    "You are not allowed to access this quotation."
            );

            return "error";
        }


        // ------------------------------------------------
        // State
        // ------------------------------------------------

        if (request.getStatus()
                != ServiceRequestStatus.QUOTATION_SENT) {

            model.addAttribute(
                    "message",
                    "This quotation is no longer available."
            );

            return "error";
        }


        // ------------------------------------------------
        // Amount validation
        // ------------------------------------------------

        if (request.getWorkerPrice() == null ||
                request.getPlatformCharge() == null ||
                request.getFinalPrice() == null) {

            model.addAttribute(
                    "message",
                    "Quotation information is incomplete."
            );

            return "error";
        }


        if (!Double.isFinite(
                request.getWorkerPrice()
        ) ||
                !Double.isFinite(
                        request.getPlatformCharge()
                ) ||
                !Double.isFinite(
                        request.getFinalPrice()
                ) ||
                request.getWorkerPrice() <= 0 ||
                request.getPlatformCharge() < 0 ||
                request.getFinalPrice() <= 0) {

            model.addAttribute(
                    "message",
                    "Quotation amount is invalid."
            );

            return "error";
        }


        // ------------------------------------------------
        // Worker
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


        model.addAttribute(
                "requestId",
                request.getId()
                        .toHexString()
        );


        model.addAttribute(
                "serviceName",
                request.getServiceName()
        );


        model.addAttribute(
                "description",
                request.getDescription()
        );


        model.addAttribute(
                "workerName",
                request.getWorkerName()
        );


        model.addAttribute(
                "workerPrice",
                request.getWorkerPrice()
        );


        model.addAttribute(
                "platformCharge",
                request.getPlatformCharge()
        );


        model.addAttribute(
                "finalPrice",
                request.getFinalPrice()
        );


        model.addAttribute(
                "action",
                action
        );


        return "quotationConfirmation";
    }


    // ====================================================
    // ACCEPT QUOTATION
    // ====================================================

    @Transactional
    public String acceptQuotation(
            String requestId,
            String userName,
            Model model
    ) {

        ServiceRequest existingRequest =
                findAndValidateQuotation(
                        requestId,
                        userName,
                        model
                );


        if (existingRequest == null) {

            return "error";
        }


        LocalDateTime now =
                LocalDateTime.now();


        Query query =
                new Query(
                        new Criteria()
                                .andOperator(

                                        Criteria.where("_id")
                                                .is(
                                                        existingRequest
                                                                .getId()
                                                ),

                                        Criteria.where("userName")
                                                .is(
                                                        userName
                                                ),

                                        Criteria.where("status")
                                                .is(
                                                        ServiceRequestStatus
                                                                .QUOTATION_SENT
                                                )
                                )
                );


        Update update =
                new Update()
                        .set(
                                "status",
                                ServiceRequestStatus
                                        .QUOTATION_ACCEPTED
                        )
                        .set(
                                "updatedAt",
                                now
                        );


        ServiceRequest request =
                mongoTemplate.findAndModify(
                        query,
                        update,
                        FindAndModifyOptions
                                .options()
                                .returnNew(true),
                        ServiceRequest.class
                );


        if (request == null) {

            model.addAttribute(
                    "message",
                    "This quotation has already been processed."
            );

            return "error";
        }


        Worker acceptedWorker =
                workerRepository
                        .findById(
                                request.getAcceptedWorkerId()
                        )
                        .orElse(null);

        // Fire-and-forget: nothing below this depends on the
        // notification's outcome, so there's no reason for this
        // request to wait on Twilio/SMTP before responding.
        workerNotificationDispatcher.notifyQuotationAccepted(
                acceptedWorker,
                request
        );


        model.addAttribute(
                "message",
                "Congratulations! You accepted the quotation."
        );


        return "quotationAccepted";
    }


    // ====================================================
    // REJECT QUOTATION
    // ====================================================

    @Transactional
    public String rejectQuotation(
            String requestId,
            String userName,
            Model model
    ) {

        ServiceRequest existingRequest =
                findAndValidateQuotation(
                        requestId,
                        userName,
                        model
                );


        if (existingRequest == null) {

            return "error";
        }


        if (existingRequest.getAcceptedWorkerId()
                == null) {

            model.addAttribute(
                    "message",
                    "Assigned worker information is missing."
            );

            return "error";
        }


        LocalDateTime now =
                LocalDateTime.now();


        Query query =
                new Query(
                        new Criteria()
                                .andOperator(

                                        Criteria.where("_id")
                                                .is(
                                                        existingRequest
                                                                .getId()
                                                ),

                                        Criteria.where("userName")
                                                .is(
                                                        userName
                                                ),

                                        Criteria.where("status")
                                                .is(
                                                        ServiceRequestStatus
                                                                .QUOTATION_SENT
                                                )
                                )
                );


        Update update =
                new Update()
                        .set(
                                "status",
                                ServiceRequestStatus
                                        .QUOTATION_REJECTED
                        )
                        .set(
                                "updatedAt",
                                now
                        );


        ServiceRequest request =
                mongoTemplate.findAndModify(
                        query,
                        update,
                        FindAndModifyOptions
                                .options()
                                .returnNew(true),
                        ServiceRequest.class
                );


        if (request == null) {

            model.addAttribute(
                    "message",
                    "This quotation has already been processed."
            );

            return "error";
        }


        Worker worker =
                workerRepository
                        .findById(
                                request.getAcceptedWorkerId()
                        )
                        .orElse(null);


        if (worker != null) {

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


        userActiveRequestLockRepository
                .deleteByUserName(
                        request.getUserName()
                );


        // Fire-and-forget, same as the accept path above — and
        // reuses `worker`, already looked up a few lines up for the
        // availability toggle, instead of querying it a second time.
        workerNotificationDispatcher.notifyQuotationRejected(
                worker,
                request
        );


        /*
         * Previously a rejected quotation was a dead end — the
         * customer had to start over with a brand new request to
         * try a different worker. This re-opens the same request and
         * re-runs matching against nearby workers, so rejecting one
         * worker's price tries the next nearest worker instead.
         */
        serviceRequestService.reopenAndRematch(
                request
        );


        model.addAttribute(
                "message",
                "Quotation rejected successfully."
        );


        return "quotationRejected";
    }


    // ====================================================
    // COMMON QUOTATION VALIDATION
    // ====================================================

    private ServiceRequest
    findAndValidateQuotation(
            String requestId,
            String userName,
            Model model
    ) {

        if (requestId == null ||
                requestId.isBlank()) {

            model.addAttribute(
                    "message",
                    "Request ID is required."
            );

            return null;
        }


        if (userName == null ||
                userName.isBlank()) {

            model.addAttribute(
                    "message",
                    "Please login to continue."
            );

            return null;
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

            return null;
        }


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

            return null;
        }


        if (request.getUserName() == null ||
                !request.getUserName()
                        .equals(userName)) {

            model.addAttribute(
                    "message",
                    "You are not allowed to access this quotation."
            );

            return null;
        }


        if (request.getStatus()
                != ServiceRequestStatus.QUOTATION_SENT) {

            model.addAttribute(
                    "message",
                    "This quotation is no longer available."
            );

            return null;
        }


        if (request.getWorkerPrice() == null ||
                request.getPlatformCharge() == null ||
                request.getFinalPrice() == null) {

            model.addAttribute(
                    "message",
                    "Quotation information is incomplete."
            );

            return null;
        }


        if (!Double.isFinite(
                request.getWorkerPrice()
        ) ||
                !Double.isFinite(
                        request.getPlatformCharge()
                ) ||
                !Double.isFinite(
                        request.getFinalPrice()
                ) ||
                request.getWorkerPrice() <= 0 ||
                request.getPlatformCharge() < 0 ||
                request.getFinalPrice() <= 0) {

            model.addAttribute(
                    "message",
                    "Quotation amount is invalid."
            );

            return null;
        }


        return request;
    }
}
