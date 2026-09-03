package net.workBridge.WorkBridge.repository.worker;

import net.workBridge.WorkBridge.entity.worker.WorkerNotification;
import net.workBridge.WorkBridge.entity.worker.enums.WorkerNotificationStatus;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface WorkerNotificationRepository
        extends MongoRepository<
        WorkerNotification,
        ObjectId
        > {


    // ====================================================
    // TOKEN
    // ====================================================

    Optional<WorkerNotification>
    findByTokenHash(
            String tokenHash
    );


    // ====================================================
    // EXPIRATION
    // ====================================================

    List<WorkerNotification>
    findByStatusAndSentAtBefore(
            WorkerNotificationStatus status,
            LocalDateTime time
    );


    // ====================================================
    // REQUEST + STATUS
    // ====================================================

    List<WorkerNotification>
    findByServiceRequestIdAndStatus(
            ObjectId serviceRequestId,
            WorkerNotificationStatus status
    );
}
