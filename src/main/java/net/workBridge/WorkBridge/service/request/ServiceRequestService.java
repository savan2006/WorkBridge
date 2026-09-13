package net.workBridge.WorkBridge.service.request;

import net.workBridge.WorkBridge.dto.request.ServiceRequestCreateRequest;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.exception.common.ResourceNotFoundException;
import net.workBridge.WorkBridge.service.location.FindDistance;
import net.workBridge.WorkBridge.service.worker.WorkerNotificationDispatcher;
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

import java.time.LocalDateTime;
import java.util.List;
import net.workBridge.WorkBridge.entity.request.UserActiveRequestLock;
import net.workBridge.WorkBridge.service.user.UserService;
import net.workBridge.WorkBridge.service.worker.WorkerService;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class ServiceRequestService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    @Autowired
    private WorkerService workerService;


    @Autowired
    private FindDistance findDistance;


    @Autowired
    private UserService userService;


    @Autowired
    private WorkerNotificationDispatcher workerNotificationDispatcher;


    @Autowired
    private WorkerRepository workerRepository;


    @Autowired
    private UserActiveRequestLockRepository
            userActiveRequestLockRepository;


    @Autowired
    private MongoTemplate mongoTemplate;


    // ====================================================
    // CREATE SERVICE REQUEST
    // ====================================================

    public ServiceRequest createServiceRequest(
            ServiceRequestCreateRequest request,
            String userName
    ) {

        if (userName == null ||
                userName.isBlank()) {

            throw new SecurityException(
                    "Authentication is required"
            );
        }


        User user =
                userService.findByUsername(
                        userName
                );


        if (user == null) {

            throw new ResourceNotFoundException(
                    "User not found"
            );
        }


        if (!user.isActive()) {

            throw new SecurityException(
                    "User account is inactive"
            );
        }


        if (user.getLatitude() == null ||
                user.getLongitude() == null) {

            throw new IllegalStateException(
                    "User location is not available"
            );
        }


        String serviceName =
                request.getServiceName()
                        .trim();


        String description =
                request.getDescription()
                        .trim();


        if (serviceName.isEmpty()) {

            throw new IllegalArgumentException(
                    "Service name is required"
            );
        }


        if (description.isEmpty()) {

            throw new IllegalArgumentException(
                    "Description is required"
            );
        }


        // ------------------------------------------------
        // User active request lock
        // ------------------------------------------------

        net.workBridge.WorkBridge.entity.request
                .UserActiveRequestLock lock =
                new net.workBridge.WorkBridge.entity.request
                        .UserActiveRequestLock();


        lock.setUserName(
                userName
        );


        lock.setCreatedAt(
                LocalDateTime.now()
        );


        try {

            userActiveRequestLockRepository.save(
                    lock
            );

        } catch (DuplicateKeyException exception) {

            throw new IllegalStateException(
                    "You already have an active service request"
            );
        }


        try {

            LocalDateTime now =
                    LocalDateTime.now();


            ServiceRequest serviceRequest =
                    new ServiceRequest();


            serviceRequest.setUserName(
                    user.getUserName()
            );


            serviceRequest.setServiceName(
                    serviceName
            );


            serviceRequest.setDescription(
                    description
            );


            serviceRequest.setStatus(
                    ServiceRequestStatus.PENDING
            );


            serviceRequest.setCreatedAt(
                    now
            );


            serviceRequest.setUpdatedAt(
                    now
            );


            ServiceRequest savedRequest =
                    serviceRequestRepository.save(
                            serviceRequest
                    );


            lock.setServiceRequestId(
                    savedRequest.getId()
            );


            userActiveRequestLockRepository.save(
                    lock
            );


            sendServiceRequestToNearestWorker(
                    savedRequest
            );


            log.info(
                    "Service request created: id={}, userName={}",
                    savedRequest.getId(),
                    userName
            );


            return savedRequest;

        } catch (Exception exception) {

            log.error(
                    "Failed to create service request for userName={}, releasing lock",
                    userName,
                    exception
            );

            userActiveRequestLockRepository
                    .deleteByUserName(
                            userName
                    );


            throw exception;
        }
    }


    // ====================================================
    // SAVE SERVICE REQUEST
    // ====================================================

    public void saveServiceRequest(
            ServiceRequest serviceRequest
    ) {

        if (serviceRequest == null) {

            throw new IllegalArgumentException(
                    "Service request cannot be null"
            );
        }


        serviceRequest.setUpdatedAt(
                LocalDateTime.now()
        );


        serviceRequestRepository.save(
                serviceRequest
        );
    }


    // ====================================================
    // VALIDATE WORKER
    // ====================================================

    public void validateWorkerForRequest(
            ServiceRequest serviceRequest,
            Worker worker
    ) {

        if (serviceRequest == null) {

            throw new IllegalArgumentException(
                    "Service request cannot be null"
            );
        }


        if (worker == null) {

            throw new ResourceNotFoundException(
                    "Worker not found"
            );
        }


        if (!worker.isActive()) {

            throw new IllegalStateException(
                    "Worker account is inactive"
            );
        }


        if (!worker.isVerified()) {

            throw new IllegalStateException(
                    "Worker is not verified"
            );
        }


        if (!worker.isAvailable()) {

            throw new IllegalStateException(
                    "Worker is not available"
            );
        }


        if (worker.getProfession() == null ||
                serviceRequest.getServiceName() == null ||
                !worker.getProfession()
                        .equalsIgnoreCase(
                                serviceRequest
                                        .getServiceName()
                        )) {

            throw new IllegalStateException(
                    "Worker is not eligible for this service"
            );
        }


        if (worker.getLatitude() == null ||
                worker.getLongitude() == null) {

            throw new IllegalStateException(
                    "Worker location is not available"
            );
        }


        User user =
                userService.findByUsername(
                        serviceRequest.getUserName()
                );


        if (user == null) {

            throw new ResourceNotFoundException(
                    "User not found"
            );
        }


        if (!user.isActive()) {

            throw new IllegalStateException(
                    "User account is inactive"
            );
        }


        if (user.getLatitude() == null ||
                user.getLongitude() == null) {

            throw new IllegalStateException(
                    "User location is not available"
            );
        }


        Double distance =
                findDistance.getDistance(
                        worker.getLatitude(),
                        worker.getLongitude(),
                        user.getLatitude(),
                        user.getLongitude()
                );


        if (distance == null) {

            throw new IllegalStateException(
                    "Unable to calculate worker distance"
            );
        }


        if (distance > 20) {

            throw new IllegalStateException(
                    "Worker is outside the service area"
            );
        }
    }


    // ====================================================
    // SEND REQUEST TO NEARBY WORKERS
    // ====================================================

    public boolean sendServiceRequestToNearestWorker(
            ServiceRequest serviceRequest
    ) {

        if (serviceRequest == null) {

            throw new IllegalArgumentException(
                    "Service request cannot be null"
            );
        }


        User user =
                userService.findByUsername(
                        serviceRequest.getUserName()
                );


        if (user == null) {

            throw new ResourceNotFoundException(
                    "User not found"
            );
        }


        if (!user.isActive()) {

            throw new IllegalStateException(
                    "User account is inactive"
            );
        }


        if (user.getLatitude() == null ||
                user.getLongitude() == null) {

            throw new IllegalStateException(
                    "User location is not available"
            );
        }


        List<Worker> workers =
                workerService
                        .findAvailableVerifiedWorkers(
                                serviceRequest
                                        .getServiceName()
                        );


        boolean workerFound =
                false;

        int notifiedCount = 0;


        for (Worker worker :
                workers) {

            if (worker == null) {

                continue;
            }


            if (!worker.isActive()) {

                continue;
            }


            if (!worker.isVerified()) {

                continue;
            }


            if (!worker.isAvailable()) {

                continue;
            }


            if (worker.getProfession() == null ||
                    serviceRequest.getServiceName() == null) {

                continue;
            }


            if (!worker.getProfession()
                    .equalsIgnoreCase(
                            serviceRequest
                                    .getServiceName()
                    )) {

                continue;
            }


            if (worker.getLatitude() == null ||
                    worker.getLongitude() == null) {

                continue;
            }


            Double distance =
                    findDistance.getDistance(
                            worker.getLatitude(),
                            worker.getLongitude(),
                            user.getLatitude(),
                            user.getLongitude()
                    );


            if (distance == null) {

                continue;
            }


            if (distance <= 20) {

                workerFound =
                        true;


                /*
                 * Dispatched async — see WorkerNotificationDispatcher
                 * for why. The person who just created this request
                 * doesn't wait on Twilio or SMTP for every nearby
                 * worker before getting their response back.
                 */
                workerNotificationDispatcher.notifyWorkerOfNewRequest(
                        worker,
                        serviceRequest
                );

                notifiedCount++;
            }
        }


        if (workerFound) {

            log.info(
                    "Service request {} matched to {} nearby worker(s)",
                    serviceRequest.getId(),
                    notifiedCount
            );

        } else {

            // Genuinely actionable: a request with no worker to notify
            // will just sit there until someone happens to check it —
            // worth being able to spot this profession/area gap.
            log.warn(
                    "Service request {} (service={}) matched NO available workers",
                    serviceRequest.getId(),
                    serviceRequest.getServiceName()
            );
        }


        return workerFound;
    }


    // ====================================================
    // REOPEN AND RE-MATCH (after a rejected quotation)
    // ====================================================

    /*
     * Called after a user rejects a worker's quotation. Previously
     * QUOTATION_REJECTED was a dead end — the customer had to create
     * a brand new request from scratch to try a different worker.
     * This instead clears the previous worker's quote from the same
     * request and re-runs the exact same nearby-worker matching used
     * for a brand new request, so rejecting a price just tries the
     * next nearest worker instead of killing the whole request.
     *
     * Returns false (without throwing) if the request has already
     * moved on by the time this runs — e.g. the user re-clicked an
     * old rejection link — since that's a normal, harmless race, not
     * an error worth surfacing to the customer.
     */
    public boolean reopenAndRematch(
            ServiceRequest request
    ) {

        if (request == null ||
                request.getId() == null) {

            return false;
        }


        LocalDateTime now =
                LocalDateTime.now();


        /*
         * Atomic transition:
         *
         * QUOTATION_REJECTED
         *         ↓
         * PENDING
         *
         * Clears every field the previous worker's quote set, so
         * this looks exactly like a freshly created request to the
         * matching logic below.
         */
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
                                                                .QUOTATION_REJECTED
                                                )
                                )
                );


        Update update =
                new Update()
                        .set(
                                "status",
                                ServiceRequestStatus.PENDING
                        )
                        .set(
                                "acceptedWorkerId",
                                null
                        )
                        .set(
                                "workerName",
                                null
                        )
                        .set(
                                "workerPrice",
                                null
                        )
                        .set(
                                "platformCharge",
                                null
                        )
                        .set(
                                "finalPrice",
                                null
                        )
                        .set(
                                "acceptedAt",
                                null
                        )
                        .set(
                                "paymentId",
                                null
                        )
                        .set(
                                "orderId",
                                null
                        )
                        .set(
                                "razorpayPaymentId",
                                null
                        )
                        .set(
                                "razorpaySignature",
                                null
                        )
                        .set(
                                "paymentStatus",
                                null
                        )
                        .set(
                                "updatedAt",
                                now
                        );


        ServiceRequest reopenedRequest =
                mongoTemplate.findAndModify(
                        query,
                        update,
                        FindAndModifyOptions
                                .options()
                                .returnNew(true),
                        ServiceRequest.class
                );


        if (reopenedRequest == null) {

            return false;
        }


        /*
         * Re-create the user's active-request lock so they stay
         * locked to this one request (same invariant a brand new
         * request creates) rather than being free to open a second,
         * unrelated request while this one is being re-matched.
         * rejectQuotation() deletes the lock right before calling
         * this, so this is filling the same gap straight back in —
         * but defensively, in case some other operation raced in a
         * lock for this user in between.
         */
        try {

            UserActiveRequestLock lock =
                    new UserActiveRequestLock();

            lock.setUserName(
                    reopenedRequest.getUserName()
            );

            lock.setServiceRequestId(
                    reopenedRequest.getId()
            );

            lock.setCreatedAt(
                    now
            );

            userActiveRequestLockRepository.save(
                    lock
            );

        } catch (DuplicateKeyException exception) {

            log.warn(
                    "Active request lock already existed while re-matching requestId={}, userName={}",
                    reopenedRequest.getId(),
                    reopenedRequest.getUserName()
            );
        }


        log.info(
                "Service request {} reopened and re-matched after a rejected quotation",
                reopenedRequest.getId()
        );


        return sendServiceRequestToNearestWorker(
                reopenedRequest
        );
    }


    // ====================================================
    // CANCEL REQUEST
    // ====================================================

    @Transactional
    public void cancelRequest(
            ObjectId requestId,
            String userName
    ) {

        if (requestId == null) {

            throw new IllegalArgumentException(
                    "Request ID is required"
            );
        }


        if (userName == null ||
                userName.isBlank()) {

            throw new SecurityException(
                    "Authentication is required"
            );
        }


        String cleanUserName =
                userName.trim();


        // ------------------------------------------------
        // Validate request existence and ownership
        // ------------------------------------------------

        ServiceRequest existingRequest =
                serviceRequestRepository
                        .findById(
                                requestId
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Service request not found"
                                )
                        );


        if (existingRequest.getUserName() == null ||
                !existingRequest.getUserName()
                        .equals(
                                cleanUserName
                        )) {

            log.warn(
                    "Unauthorized cancel attempt: userName={} tried to cancel request {} owned by {}",
                    cleanUserName,
                    requestId,
                    existingRequest.getUserName()
            );

            throw new SecurityException(
                    "You are not allowed to cancel this request"
            );
        }


        ServiceRequestStatus currentStatus =
                existingRequest.getStatus();


        // ------------------------------------------------
        // Business transition validation
        // ------------------------------------------------

        if (currentStatus ==
                ServiceRequestStatus.WORK_STARTED ||
                currentStatus ==
                        ServiceRequestStatus.IN_PROGRESS ||
                currentStatus ==
                        ServiceRequestStatus.WORKER_COMPLETED ||
                currentStatus ==
                        ServiceRequestStatus.PAYMENT_PENDING ||
                currentStatus ==
                        ServiceRequestStatus.PAYMENT_SUCCESS ||
                currentStatus ==
                        ServiceRequestStatus.COMPLETED ||
                currentStatus ==
                        ServiceRequestStatus.CLOSED) {

            throw new IllegalStateException(
                    "Request cannot be cancelled at this stage"
            );
        }


        if (currentStatus ==
                ServiceRequestStatus.CANCELLED) {

            throw new IllegalStateException(
                    "Request is already cancelled"
            );
        }


        /*
         * Only these states are cancellable.
         *
         * Keep this list explicit instead of accepting every state
         * that is not listed above.
         */
        if (currentStatus !=
                ServiceRequestStatus.PENDING &&
                currentStatus !=
                        ServiceRequestStatus.ACCEPTED &&
                currentStatus !=
                        ServiceRequestStatus.QUOTATION_SENT &&
                currentStatus !=
                        ServiceRequestStatus.QUOTATION_ACCEPTED &&
                currentStatus !=
                        ServiceRequestStatus.OTP_SENT &&
                currentStatus !=
                        ServiceRequestStatus.DISPUTE) {

            throw new IllegalStateException(
                    "Request cannot be cancelled at this stage"
            );
        }


        LocalDateTime now =
                LocalDateTime.now();


        // =================================================
        // ATOMIC CANCEL
        // =================================================

        Query query =
                new Query(
                        new Criteria()
                                .andOperator(

                                        Criteria.where("_id")
                                                .is(
                                                        requestId
                                                ),

                                        Criteria.where("userName")
                                                .is(
                                                        cleanUserName
                                                ),

                                        new Criteria()
                                                .orOperator(

                                                        Criteria.where(
                                                                "status"
                                                        ).is(
                                                                ServiceRequestStatus
                                                                        .PENDING
                                                        ),

                                                        Criteria.where(
                                                                "status"
                                                        ).is(
                                                                ServiceRequestStatus
                                                                        .ACCEPTED
                                                        ),

                                                        Criteria.where(
                                                                "status"
                                                        ).is(
                                                                ServiceRequestStatus
                                                                        .QUOTATION_SENT
                                                        ),

                                                        Criteria.where(
                                                                "status"
                                                        ).is(
                                                                ServiceRequestStatus
                                                                        .QUOTATION_ACCEPTED
                                                        ),

                                                        Criteria.where(
                                                                "status"
                                                        ).is(
                                                                ServiceRequestStatus
                                                                        .OTP_SENT
                                                        ),

                                                        Criteria.where(
                                                                "status"
                                                        ).is(
                                                                ServiceRequestStatus
                                                                        .DISPUTE
                                                        )
                                                )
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


        ServiceRequest cancelledRequest =
                mongoTemplate.findAndModify(
                        query,
                        update,
                        FindAndModifyOptions
                                .options()
                                .returnNew(true),
                        ServiceRequest.class
                );


        if (cancelledRequest == null) {

            /*
             * Another concurrent operation changed the request
             * before this cancellation could win.
             */
            throw new IllegalStateException(
                    "Request was already processed or cannot be cancelled."
            );
        }


        log.info(
                "Service request {} cancelled by userName={} (was {})",
                requestId,
                cleanUserName,
                currentStatus
        );


        // ------------------------------------------------
        // Release user active request lock
        // ------------------------------------------------

        userActiveRequestLockRepository
                .deleteByUserName(
                        cleanUserName
                );


        // ------------------------------------------------
        // Release worker
        // ------------------------------------------------

        if (cancelledRequest
                .getAcceptedWorkerId() != null) {

            Worker worker =
                    workerRepository
                            .findById(
                                    cancelledRequest
                                            .getAcceptedWorkerId()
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
        }
    }
}
