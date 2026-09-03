package net.workBridge.WorkBridge.service.admin;

import net.workBridge.WorkBridge.dto.request.RequestTimelineResponse;
import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.dto.admin.AdminRequestResponse;
import net.workBridge.WorkBridge.mapper.admin.AdminRequestMapper;
import net.workBridge.WorkBridge.entity.rating.Rating;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.exception.common.ResourceNotFoundException;
import net.workBridge.WorkBridge.repository.rating.RatingRepository;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.request.UserActiveRequestLockRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import net.workBridge.WorkBridge.service.admin.AuditLogService;
import net.workBridge.WorkBridge.service.request.CompletionService;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class AdminRequestService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    @Autowired
    private RatingRepository ratingRepository;


    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private AdminRequestMapper adminRequestMapper;


    @Autowired
    private UserActiveRequestLockRepository
            userActiveRequestLockRepository;


    @Autowired
    private AuditLogService auditLogService;


    @Autowired
    private CompletionService completionService;


    @Autowired
    private MongoTemplate mongoTemplate;


    // ====================================================
    // GET ALL REQUESTS
    // ====================================================

    public List<AdminRequestResponse> getAllRequests() {

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();


        List<AdminRequestResponse> response =
                new ArrayList<>();


        for (ServiceRequest request :
                requests) {

            response.add(
                    adminRequestMapper.convert(request)
            );
        }


        return response;
    }


    // ====================================================
    // GET REQUEST BY ID
    // ====================================================

    public AdminRequestResponse getRequestById(
            String requestId
    ) {

        ObjectId id =
                convertObjectId(
                        requestId
                );


        ServiceRequest request =
                serviceRequestRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Service request not found"
                                )
                        );


        return adminRequestMapper.convert(
                request
        );
    }


    // ====================================================
    // GET REQUESTS BY STATUS
    // ====================================================

    public List<AdminRequestResponse> getRequestsByStatus(
            ServiceRequestStatus status
    ) {

        if (status == null) {

            throw new IllegalArgumentException(
                    "Request status is required"
            );
        }


        List<ServiceRequest> requests =
                serviceRequestRepository
                        .findByStatus(
                                status
                        );


        List<AdminRequestResponse> response =
                new ArrayList<>();


        for (ServiceRequest request :
                requests) {

            response.add(
                    adminRequestMapper.convert(request)
            );
        }


        return response;
    }


    // ====================================================
    // CANCEL REQUEST
    // ====================================================

    public boolean cancelRequest(
            String requestId
    ) {

        ObjectId id =
                convertObjectId(
                        requestId
                );


        ServiceRequest existingRequest =
                serviceRequestRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Service request not found"
                                )
                        );


        ServiceRequestStatus oldStatus =
                existingRequest.getStatus();


        if (oldStatus ==
                ServiceRequestStatus.COMPLETED ||
                oldStatus ==
                        ServiceRequestStatus.CLOSED) {

            throw new IllegalStateException(
                    "Completed or closed request cannot be cancelled"
            );
        }


        if (oldStatus ==
                ServiceRequestStatus.CANCELLED) {

            throw new IllegalStateException(
                    "Service request is already cancelled"
            );
        }


        LocalDateTime now =
                LocalDateTime.now();


        // =================================================
        // ATOMIC ADMIN CANCELLATION
        // =================================================

        Query query =
                new Query(
                        new Criteria()
                                .andOperator(

                                        Criteria.where("_id")
                                                .is(id),

                                        Criteria.where("status")
                                                .is(oldStatus)
                                )
                );


        Update update =
                new Update()
                        .set(
                                "status",
                                ServiceRequestStatus
                                        .CANCELLED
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

            throw new IllegalStateException(
                    "Request was changed by another operation. "
                            + "Please reload the request and try again."
            );
        }


        // ------------------------------------------------
        // Invalidate completion links
        // ------------------------------------------------

        completionService.invalidateTokens(
                request.getId()
        );


        // ------------------------------------------------
        // Release worker
        // ------------------------------------------------

        releaseWorker(
                request,
                now
        );


        // ------------------------------------------------
        // Release user lock
        // ------------------------------------------------

        releaseUserLock(
                request
        );


        // ------------------------------------------------
        // Audit
        // ------------------------------------------------

        auditLogService.log(
                "ADMIN_CANCEL_REQUEST",
                "SERVICE_REQUEST",
                request.getId()
                        .toHexString(),
                "Request cancelled by administrator. Previous status: "
                        + oldStatus
        );


        log.warn(
                "Service request CANCELLED by admin: requestId={}, previousStatus={}",
                request.getId(),
                oldStatus
        );


        return true;
    }


    // ====================================================
    // FORCE CLOSE REQUEST
    // ====================================================

    public boolean closeRequest(
            String requestId
    ) {

        ObjectId id =
                convertObjectId(
                        requestId
                );


        ServiceRequest existingRequest =
                serviceRequestRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Service request not found"
                                )
                        );


        ServiceRequestStatus oldStatus =
                existingRequest.getStatus();


        if (oldStatus ==
                ServiceRequestStatus.CLOSED) {

            throw new IllegalStateException(
                    "Service request is already closed"
            );
        }


        LocalDateTime now =
                LocalDateTime.now();


        // =================================================
        // ATOMIC ADMIN FORCE CLOSE
        // =================================================

        Query query =
                new Query(
                        new Criteria()
                                .andOperator(

                                        Criteria.where("_id")
                                                .is(id),

                                        Criteria.where("status")
                                                .is(oldStatus)
                                )
                );


        Update update =
                new Update()
                        .set(
                                "status",
                                ServiceRequestStatus
                                        .CLOSED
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

            throw new IllegalStateException(
                    "Request was changed by another operation. "
                            + "Please reload the request and try again."
            );
        }


        // ------------------------------------------------
        // Invalidate completion links
        // ------------------------------------------------

        completionService.invalidateTokens(
                request.getId()
        );


        // ------------------------------------------------
        // Release worker
        // ------------------------------------------------

        releaseWorker(
                request,
                now
        );


        // ------------------------------------------------
        // Release user lock
        // ------------------------------------------------

        releaseUserLock(
                request
        );


        // ------------------------------------------------
        // Audit
        // ------------------------------------------------

        auditLogService.log(
                "ADMIN_FORCE_CLOSE_REQUEST",
                "SERVICE_REQUEST",
                request.getId()
                        .toHexString(),
                "Request force-closed by administrator. Previous status: "
                        + oldStatus
        );


        log.warn(
                "Service request FORCE-CLOSED by admin: requestId={}, previousStatus={}",
                request.getId(),
                oldStatus
        );


        return true;
    }


    // ====================================================
    // REQUEST TIMELINE
    // ====================================================

    public RequestTimelineResponse timeline(
            String requestId
    ) {

        ObjectId id =
                convertObjectId(
                        requestId
                );


        ServiceRequest request =
                serviceRequestRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Service request not found"
                                )
                        );


        RequestTimelineResponse response =
                new RequestTimelineResponse();


        response.setRequestId(
                request.getId()
                        .toHexString()
        );


        response.setUserName(
                request.getUserName()
        );


        response.setServiceName(
                request.getServiceName()
        );


        if (request.getAcceptedWorkerId()
                != null) {

            response.setWorkerId(
                    request.getAcceptedWorkerId()
                            .toHexString()
            );
        }


        if (request.getStatus()
                != null) {

            response.setStatus(
                    request.getStatus()
                            .name()
            );
        }


        if (request.getCreatedAt()
                != null) {

            response.setCreatedAt(
                    request.getCreatedAt()
                            .toString()
            );
        }


        if (request.getAcceptedAt()
                != null) {

            response.setAcceptedAt(
                    request.getAcceptedAt()
                            .toString()
            );
        }


        if (request.getOtpSentAt()
                != null) {

            response.setOtpSentAt(
                    request.getOtpSentAt()
                            .toString()
            );
        }


        if (request.getOtpVerifiedAt()
                != null) {

            response.setOtpVerifiedAt(
                    request.getOtpVerifiedAt()
                            .toString()
            );
        }


        if (request.getWorkStartedAt()
                != null) {

            response.setWorkStartedAt(
                    request.getWorkStartedAt()
                            .toString()
            );
        }


        if (request.getCompletedAt()
                != null) {

            response.setCompletedAt(
                    request.getCompletedAt()
                            .toString()
            );
        }


        response.setPaymentStatus(
                request.getPaymentStatus()
        );


        response.setPaymentCompleted(
                "SUCCESS".equals(
                        request.getPaymentStatus()
                )
        );


        if (request.getUpdatedAt()
                != null) {

            response.setUpdatedAt(
                    request.getUpdatedAt()
                            .toString()
            );
        }


        return response;
    }


    // ====================================================
    // OTP STATUS
    // ====================================================

    public boolean otpVerified(
            String requestId
    ) {

        ObjectId id =
                convertObjectId(
                        requestId
                );


        ServiceRequest request =
                serviceRequestRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Service request not found"
                                )
                        );


        return request.getOtpVerifiedAt()
                != null;
    }


    // ====================================================
    // PAYMENT STATUS
    // ====================================================

    public String paymentStatus(
            String requestId
    ) {

        ObjectId id =
                convertObjectId(
                        requestId
                );


        ServiceRequest request =
                serviceRequestRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Service request not found"
                                )
                        );


        if (request.getPaymentStatus()
                == null) {

            return "PAYMENT NOT DONE";
        }


        return request.getPaymentStatus();
    }


    // ====================================================
    // RATING
    // ====================================================

    public Integer rating(
            String requestId
    ) {

        ObjectId id =
                convertObjectId(
                        requestId
                );


        serviceRequestRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Service request not found"
                        )
                );


        Rating rating =
                ratingRepository
                        .findByServiceRequestId(
                                id
                        );


        if (rating == null) {

            return null;
        }


        return rating.getRating();
    }


    // ====================================================
    // REVIEW
    // ====================================================

    public String review(
            String requestId
    ) {

        ObjectId id =
                convertObjectId(
                        requestId
                );


        serviceRequestRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Service request not found"
                        )
                );


        Rating rating =
                ratingRepository
                        .findByServiceRequestId(
                                id
                        );


        if (rating == null) {

            return null;
        }


        return rating.getReview();
    }


    // ====================================================
    // CONVERT REQUEST → DTO
    // ====================================================

    // ====================================================
    // RELEASE WORKER
    // ====================================================

    private void releaseWorker(
            ServiceRequest request,
            LocalDateTime now
    ) {

        if (request.getAcceptedWorkerId()
                == null) {

            return;
        }


        Worker worker =
                workerRepository
                        .findById(
                                request.getAcceptedWorkerId()
                        )
                        .orElse(null);


        if (worker == null) {

            return;
        }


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


    // ====================================================
    // RELEASE USER LOCK
    // ====================================================

    private void releaseUserLock(
            ServiceRequest request
    ) {

        if (request.getUserName() == null ||
                request.getUserName().isBlank()) {

            return;
        }


        userActiveRequestLockRepository
                .deleteByUserName(
                        request.getUserName()
                );
    }


    // ====================================================
    // OBJECT ID
    // ====================================================

    private ObjectId convertObjectId(
            String value
    ) {

        if (value == null ||
                value.isBlank()) {

            throw new IllegalArgumentException(
                    "Request ID is required"
            );
        }


        try {

            return new ObjectId(
                    value
            );

        } catch (IllegalArgumentException exception) {

            throw new IllegalArgumentException(
                    "Invalid request ID"
            );
        }
    }
}
