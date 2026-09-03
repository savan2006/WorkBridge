package net.workBridge.WorkBridge.service.payment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.razorpay.Utils;
import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.entity.payment.RazorpayWebhookEvent;
import net.workBridge.WorkBridge.repository.payment.RazorpayWebhookEventRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;

@Service
@Slf4j
public class RazorpayWebhookService {

    private static final long MAX_EVENT_AGE_SECONDS =
            5 * 60;


    private final RazorpayProperties razorpayProperties;

    private final RazorpayWebhookEventRepository
            webhookEventRepository;

    private final ObjectMapper objectMapper;


    public RazorpayWebhookService(
            RazorpayProperties razorpayProperties,
            RazorpayWebhookEventRepository webhookEventRepository,
            ObjectMapper objectMapper
    ) {
        this.razorpayProperties =
                razorpayProperties;

        this.webhookEventRepository =
                webhookEventRepository;

        this.objectMapper =
                objectMapper;
    }


    // ====================================================
    // RECEIVE WEBHOOK
    // ====================================================

    public WebhookReceiveResult receiveWebhook(
            String rawPayload,
            String signature,
            String eventId,
            String eventType
    ) {

        // ------------------------------------------------
        // Basic validation
        // ------------------------------------------------

        if (rawPayload == null ||
                rawPayload.isBlank()) {

            throw new IllegalArgumentException(
                    "Webhook payload is required."
            );
        }


        if (signature == null ||
                signature.isBlank()) {

            log.warn(
                    "Webhook rejected: signature header missing. eventId={}",
                    eventId
            );

            throw new SecurityException(
                    "Webhook signature is missing."
            );
        }


        if (eventId == null ||
                eventId.isBlank()) {

            throw new IllegalArgumentException(
                    "Webhook event ID is required."
            );
        }


        // =================================================
        // VERIFY RAW BODY SIGNATURE
        // =================================================

        try {

            Utils.verifyWebhookSignature(
                    rawPayload,
                    signature.trim(),
                    razorpayProperties
                            .getWebhookSecret()
            );

        } catch (Exception exception) {

            log.warn(
                    "Webhook rejected: HMAC signature verification "
                            + "failed (possible forged request). eventId={}",
                    eventId
            );

            throw new SecurityException(
                    "Webhook signature verification failed."
            );
        }


        // =================================================
        // PARSE PAYLOAD AFTER SIGNATURE CHECK
        // =================================================

        JsonNode root;


        try {

            root =
                    objectMapper.readTree(
                            rawPayload
                    );

        } catch (Exception exception) {

            throw new IllegalArgumentException(
                    "Invalid webhook JSON."
            );
        }


        String payloadEventType =
                root.path("event")
                        .asText(
                                ""
                        );


        String cleanEventType;


        if (payloadEventType != null &&
                !payloadEventType.isBlank()) {

            cleanEventType =
                    payloadEventType.trim();

        } else {

            cleanEventType =
                    eventType == null
                            ? null
                            : eventType.trim();
        }


        // =================================================
        // CREATED_AT
        // =================================================

        JsonNode createdAtNode =
                root.path(
                        "created_at"
                );


        if (createdAtNode.isMissingNode() ||
                !createdAtNode.isNumber()) {

            log.warn(
                    "Webhook rejected: created_at missing/non-numeric. eventId={}",
                    eventId
            );

            throw new SecurityException(
                    "Webhook created_at timestamp is missing."
            );
        }


        long eventCreatedAt;


        try {

            eventCreatedAt =
                    createdAtNode.longValue();

        } catch (Exception exception) {

            log.warn(
                    "Webhook rejected: created_at could not be parsed. eventId={}",
                    eventId
            );

            throw new SecurityException(
                    "Invalid webhook created_at timestamp."
            );
        }


        // =================================================
        // REPLAY PROTECTION
        // =================================================

        long nowSeconds =
                Instant.now()
                        .getEpochSecond();


        long ageSeconds =
                nowSeconds -
                        eventCreatedAt;


        /*
         * A significantly future-dated event is also rejected.
         *
         * Allow a small amount of clock skew.
         */
        if (ageSeconds > MAX_EVENT_AGE_SECONDS ||
                ageSeconds < -MAX_EVENT_AGE_SECONDS) {

            log.warn(
                    "Webhook rejected: event outside allowed time window "
                            + "(possible replay attempt). eventId={}, ageSeconds={}",
                    eventId,
                    ageSeconds
            );

            throw new SecurityException(
                    "Webhook event is outside the allowed time window."
            );
        }


        // =================================================
        // DUPLICATE EVENT
        // =================================================

        String cleanEventId =
                eventId.trim();


        RazorpayWebhookEvent existingEvent =
                webhookEventRepository
                        .findByEventId(
                                cleanEventId
                        )
                        .orElse(null);


        if (existingEvent != null) {

            log.info(
                    "Webhook duplicate (already received): eventId={}, status={}",
                    cleanEventId,
                    existingEvent.getStatus()
            );

            return new WebhookReceiveResult(
                    false,
                    true,
                    existingEvent.getStatus()
            );
        }


        // =================================================
        // SAVE EVENT
        // =================================================

        RazorpayWebhookEvent webhookEvent =
                new RazorpayWebhookEvent();


        webhookEvent.setEventId(
                cleanEventId
        );


        webhookEvent.setEventType(
                cleanEventType
        );


        webhookEvent.setPayload(
                rawPayload
        );


        webhookEvent.setSignature(
                signature.trim()
        );


        webhookEvent.setEventCreatedAt(
                eventCreatedAt
        );


        webhookEvent.setStatus(
                "RECEIVED"
        );


        webhookEvent.setReceivedAt(
                LocalDateTime.now()
        );


        try {

            webhookEventRepository.save(
                    webhookEvent
            );

        } catch (DuplicateKeyException exception) {

            /*
             * Another application instance inserted this event
             * at the same time.
             *
             * The unique eventId index is the final race protection.
             */
            log.info(
                    "Webhook duplicate (concurrent insert race): eventId={}",
                    cleanEventId
            );

            return new WebhookReceiveResult(
                    false,
                    true,
                    "RECEIVED"
            );
        }


        log.info(
                "Webhook accepted and stored: eventId={}, eventType={}",
                cleanEventId,
                cleanEventType
        );

        return new WebhookReceiveResult(
                true,
                false,
                "RECEIVED"
        );
    }


    // ====================================================
    // RESULT
    // ====================================================

    public record WebhookReceiveResult(
            boolean accepted,
            boolean duplicate,
            String status
    ) {
    }
}
