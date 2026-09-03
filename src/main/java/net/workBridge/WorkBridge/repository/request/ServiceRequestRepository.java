package net.workBridge.WorkBridge.repository.request;

import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.request.enums.ServiceRequestStatus;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ServiceRequestRepository
        extends MongoRepository<ServiceRequest, ObjectId> {


    // ====================================================
    // USER REQUESTS
    // ====================================================

    List<ServiceRequest>
    findByUserName(
            String userName
    );


    List<ServiceRequest>
    findByUserNameAndStatus(
            String userName,
            ServiceRequestStatus status
    );


    List<ServiceRequest>
    findByUserNameAndStatusIn(
            String userName,
            List<ServiceRequestStatus> statuses
    );


    // ====================================================
    // WORKER REQUESTS
    // ====================================================

    List<ServiceRequest>
    findByAcceptedWorkerId(
            ObjectId workerId
    );


    List<ServiceRequest>
    findByAcceptedWorkerIdAndStatus(
            ObjectId workerId,
            ServiceRequestStatus status
    );


    List<ServiceRequest>
    findByAcceptedWorkerIdAndStatusIn(
            ObjectId workerId,
            List<ServiceRequestStatus> statuses
    );


    // ====================================================
    // STATUS
    // ====================================================

    List<ServiceRequest>
    findByStatus(
            ServiceRequestStatus status
    );


    long countByStatus(
            ServiceRequestStatus status
    );


    // ====================================================
    // EXPIRATION
    // ====================================================

    List<ServiceRequest>
    findByStatusAndCreatedAtBefore(
            ServiceRequestStatus status,
            LocalDateTime time
    );


    List<ServiceRequest>
    findByStatusAndUpdatedAtBefore(
            ServiceRequestStatus status,
            LocalDateTime time
    );


    // ====================================================
    // PAYMENT
    // ====================================================

    List<ServiceRequest>
    findByPaymentStatus(
            String paymentStatus
    );


    Optional<ServiceRequest>
    findByOrderId(
            String orderId
    );


    Optional<ServiceRequest>
    findByOrderIdAndUserName(
            String orderId,
            String userName
    );


    // ====================================================
    // ALL REQUESTS
    // ====================================================

    List<ServiceRequest>
    findAll();
}
