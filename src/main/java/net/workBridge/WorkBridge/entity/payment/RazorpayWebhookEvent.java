package net.workBridge.WorkBridge.entity.payment;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Document(collection = "RazorpayWebhookEvent")
@CompoundIndex(
        name = "webhook_status_received_idx",
        def = "{'status': 1, 'receivedAt': 1}"
)
public class RazorpayWebhookEvent {

    @Id
    private ObjectId id;


    @Indexed(unique = true)
    private String eventId;


    private String eventType;


    private String payload;


    private String signature;


    /*
     * Timestamp supplied by Razorpay inside the webhook payload.
     */
    private Long eventCreatedAt;


    /*
     * RECEIVED
     * PROCESSING
     * PROCESSED
     * FAILED
     */
    private String status;


    private LocalDateTime receivedAt;


    private LocalDateTime processedAt;


    private String errorMessage;
}
