package net.workBridge.WorkBridge.service.request;

import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.worker.WorkerNotification;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import net.workBridge.WorkBridge.entity.worker.enums.WorkerNotificationStatus;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import net.workBridge.WorkBridge.repository.request.UserActiveRequestLockRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerNotificationRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class RequestExpirationService {

    private static final long REQUEST_EXPIRY_MINUTES = 30;

    private static final long QUOTATION_EXPIRY_HOURS = 24;

    private static final long NOTIFICATION_EXPIRY_HOURS = 24;


    @Autowired
    private ServiceRequestRepository
            serviceRequestRepository;


    @Autowired
    private UserActiveRequestLockRepository
            userActiveRequestLockRepository;


    @Autowired
    private WorkerNotificationRepository
            workerNotificationRepository;


    @Autowired
    private WorkerRepository
            workerRepository;


    @Autowired
    private CompletionService
            completionService;


    @Autowired
    private MongoTemplate
            mongoTemplate;


    // ====================================================
    // RUN EVERY 5 MINUTES
    // ====================================================

    @Scheduled(fixedDelay = 300000)
    public void checkExpiredData() {

        expirePendingRequests();

        expireQuotations();

        expireWorkerNotifications();
    }


    // ====================================================
    // EXPIRE PENDING REQUESTS
    // ====================================================

    private void expirePendingRequests() {

        LocalDateTime now =
                LocalDateTime.now();


        LocalDateTime expiryTime =
                now.minusMinutes(
                        REQUEST_EXPIRY_MINUTES
                );


        List<ServiceRequest> requests =
                serviceRequestRepository
                        .findByStatusAndCreatedAtBefore(
                                ServiceRequestStatus.PENDING,
                                expiryTime
                        );


        for (ServiceRequest request :
                requests) {

            if (request == null ||
                    request.getId() == null) {

                continue;
            }


            /*
             * Atomic transition:
             *
             * PENDING
             *     +
             * createdAt < expiryTime
             *     ↓
             * CANCELLED
             *
             * If another operation has already changed the
             * request, findAndModify returns null and we do
             * nothing.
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
                                                                    .PENDING
                                                    ),

                                            Criteria.where("createdAt")
                                                    .lt(
                                                            expiryTime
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

                continue;
            }


            completionService.invalidateTokens(
                    cancelledRequest.getId()
            );


            releaseUserLock(
                    cancelledRequest
            );
        }
    }


    // ====================================================
    // EXPIRE QUOTATIONS
    // ====================================================

    private void expireQuotations() {

        LocalDateTime now =
                LocalDateTime.now();


        LocalDateTime expiryTime =
                now.minusHours(
                        QUOTATION_EXPIRY_HOURS
                );


        List<ServiceRequest> requests =
                serviceRequestRepository
                        .findByStatusAndUpdatedAtBefore(
                                ServiceRequestStatus.QUOTATION_SENT,
                                expiryTime
                        );


        for (ServiceRequest request :
                requests) {

            if (request == null ||
                    request.getId() == null) {

                continue;
            }


            /*
             * Atomic transition:
             *
             * QUOTATION_SENT
             *       +
             * updatedAt < expiryTime
             *       ↓
             * CANCELLED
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
                                                                    .QUOTATION_SENT
                                                    ),

                                            Criteria.where("updatedAt")
                                                    .lt(
                                                            expiryTime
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

                continue;
            }


            completionService.invalidateTokens(
                    cancelledRequest.getId()
            );


            releaseWorker(
                    cancelledRequest,
                    now
            );


            releaseUserLock(
                    cancelledRequest
            );


            expireNotificationsForRequest(
                    cancelledRequest
            );
        }
    }


    // ====================================================
    // EXPIRE WORKER NOTIFICATIONS
    // ====================================================

    private void expireWorkerNotifications() {

        LocalDateTime expiryTime =
                LocalDateTime.now()
                        .minusHours(
                                NOTIFICATION_EXPIRY_HOURS
                        );


        List<WorkerNotification> notifications =
                workerNotificationRepository
                        .findByStatusAndSentAtBefore(
                                WorkerNotificationStatus.SENT,
                                expiryTime
                        );


        for (WorkerNotification notification :
                notifications) {

            if (notification == null ||
                    notification.getId() == null) {

                continue;
            }


            LocalDateTime now =
                    LocalDateTime.now();


            /*
             * Atomic notification transition:
             *
             * SENT
             *   +
             * sentAt < expiryTime
             *   ↓
             * EXPIRED
             */
            Query query =
                    new Query(
                            new Criteria()
                                    .andOperator(

                                            Criteria.where("_id")
                                                    .is(
                                                            notification
                                                                    .getId()
                                                    ),

                                            Criteria.where("status")
                                                    .is(
                                                            WorkerNotificationStatus
                                                                    .SENT
                                                    ),

                                            Criteria.where("sentAt")
                                                    .lt(
                                                            expiryTime
                                                    )
                                    )
                    );


            Update update =
                    new Update()
                            .set(
                                    "status",
                                    WorkerNotificationStatus
                                            .EXPIRED
                            )
                            .set(
                                    "expiredAt",
                                    now
                            );


            mongoTemplate.findAndModify(
                    query,
                    update,
                    FindAndModifyOptions
                            .options()
                            .returnNew(true),
                    WorkerNotification.class
            );
        }
    }


    // ====================================================
    // EXPIRE NOTIFICATIONS FOR REQUEST
    // ====================================================

    private void expireNotificationsForRequest(
            ServiceRequest request
    ) {

        if (request == null ||
                request.getId() == null) {

            return;
        }


        List<WorkerNotification> notifications =
                workerNotificationRepository
                        .findByServiceRequestIdAndStatus(
                                request.getId(),
                                WorkerNotificationStatus.SENT
                        );


        for (WorkerNotification notification :
                notifications) {

            if (notification == null ||
                    notification.getId() == null) {

                continue;
            }


            LocalDateTime now =
                    LocalDateTime.now();


            /*
             * Do not blindly save the object we previously read.
             * Only SENT notifications can become EXPIRED.
             */
            Query query =
                    new Query(
                            new Criteria()
                                    .andOperator(

                                            Criteria.where("_id")
                                                    .is(
                                                            notification
                                                                    .getId()
                                                    ),

                                            Criteria.where("status")
                                                    .is(
                                                            WorkerNotificationStatus
                                                                    .SENT
                                                    )
                                    )
                    );


            Update update =
                    new Update()
                            .set(
                                    "status",
                                    WorkerNotificationStatus
                                            .EXPIRED
                            )
                            .set(
                                    "expiredAt",
                                    now
                            );


            mongoTemplate.findAndModify(
                    query,
                    update,
                    FindAndModifyOptions
                            .options()
                            .returnNew(true),
                    WorkerNotification.class
            );
        }
    }


    // ====================================================
    // RELEASE USER LOCK
    // ====================================================

    private void releaseUserLock(
            ServiceRequest request
    ) {

        if (request == null ||
                request.getUserName() == null ||
                request.getUserName().isBlank()) {

            return;
        }


        userActiveRequestLockRepository
                .deleteByUserName(
                        request.getUserName()
                );
    }


    // ====================================================
    // RELEASE WORKER
    // ====================================================

    private void releaseWorker(
            ServiceRequest request,
            LocalDateTime now
    ) {

        if (request == null ||
                request.getAcceptedWorkerId() == null) {

            return;
        }


        ObjectId workerId =
                request.getAcceptedWorkerId();


        /*
         * Worker is released only when the account itself is
         * still active and verified.
         */
        Query query =
                new Query(
                        new Criteria()
                                .andOperator(

                                        Criteria.where("_id")
                                                .is(
                                                        workerId
                                                ),

                                        Criteria.where("active")
                                                .is(true),

                                        Criteria.where("verified")
                                                .is(true)
                                )
                );


        Update update =
                new Update()
                        .set(
                                "available",
                                true
                        )
                        .set(
                                "updatedAt",
                                now
                        );


        mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions
                        .options()
                        .returnNew(true),
                Worker.class
        );
    }
}
