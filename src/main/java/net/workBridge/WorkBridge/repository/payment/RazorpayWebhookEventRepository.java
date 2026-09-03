package net.workBridge.WorkBridge.repository.payment;

import net.workBridge.WorkBridge.entity.payment.RazorpayWebhookEvent;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RazorpayWebhookEventRepository
        extends MongoRepository<RazorpayWebhookEvent, ObjectId> {

    Optional<RazorpayWebhookEvent>
    findByEventId(
            String eventId
    );


    boolean existsByEventId(
            String eventId
    );


    List<RazorpayWebhookEvent>
    findByStatusOrderByReceivedAtAsc(
            String status
    );


    List<RazorpayWebhookEvent>
    findByStatusAndReceivedAtBefore(
            String status,
            LocalDateTime time
    );


    long countByStatus(
            String status
    );
}
