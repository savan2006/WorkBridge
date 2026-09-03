package net.workBridge.WorkBridge.service.payment;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.entity.payment.RazorpayWebhookEvent;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@Slf4j
public class RazorpayWebhookEventProcessor {

    private static final int MAX_PROCESSING_MINUTES = 10;


    private final RazorpayWebhookPaymentProcessor
            paymentProcessor;

    private final MongoTemplate mongoTemplate;


    public RazorpayWebhookEventProcessor(
            RazorpayWebhookPaymentProcessor paymentProcessor,
            MongoTemplate mongoTemplate
    ) {
        this.paymentProcessor =
                paymentProcessor;

        this.mongoTemplate =
                mongoTemplate;
    }


    // ====================================================
    // PROCESS EVENTS
    // ====================================================

    @Scheduled(
            fixedDelay = 2000
    )
    public void processNextEvents() {

        reclaimStaleEvents();


        /*
         * Process only a small number of events per scheduler run.
         */
        for (int i = 0; i < 10; i++) {

            RazorpayWebhookEvent event =
                    claimNextEvent();


            if (event == null) {

                return;
            }


            processEvent(
                    event
            );
        }
    }


    // ====================================================
    // CLAIM NEXT EVENT
    // ====================================================

    private RazorpayWebhookEvent claimNextEvent() {

        Query query =
                new Query(
                        Criteria.where("status")
                                .is("RECEIVED")
                );


        /*
         * The oldest received webhook is processed first.
         *
         * Sort belongs to Query, not FindAndModifyOptions.
         */
        query.with(
                Sort.by(
                        Sort.Direction.ASC,
                        "receivedAt"
                )
        );


        Update update =
                new Update()
                        .set(
                                "status",
                                "PROCESSING"
                        );


        return mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions
                        .options()
                        .returnNew(true),
                RazorpayWebhookEvent.class
        );
    }


    // ====================================================
    // PROCESS EVENT
    // ====================================================

    private void processEvent(
            RazorpayWebhookEvent event
    ) {

        try {

            paymentProcessor.process(
                    event.getEventType(),
                    event.getPayload()
            );


            updateStatus(
                    event,
                    "PROCESSED",
                    null
            );

            log.info(
                    "Razorpay webhook processed successfully: eventId={}, eventType={}",
                    event.getEventId(),
                    event.getEventType()
            );


        } catch (Exception exception) {

            log.error(
                    "Razorpay webhook processing failed eventId={}",
                    event.getEventId(),
                    exception
            );


            updateStatus(
                    event,
                    "FAILED",
                    sanitizeError(
                            exception.getMessage()
                    )
            );
        }
    }


    // ====================================================
    // RECLAIM STALE EVENTS
    // ====================================================

    private void reclaimStaleEvents() {

        LocalDateTime threshold =
                LocalDateTime.now()
                        .minusMinutes(
                                MAX_PROCESSING_MINUTES
                        );


        Query query =
                new Query(
                        Criteria.where("status")
                                .is("PROCESSING")
                                .and("receivedAt")
                                .lt(threshold)
                );


        Update update =
                new Update()
                        .set(
                                "status",
                                "RECEIVED"
                        )
                        .set(
                                "errorMessage",
                                "Previous processing attempt timed out."
                        );


        com.mongodb.client.result.UpdateResult result =
                mongoTemplate.updateMulti(
                        query,
                        update,
                        RazorpayWebhookEvent.class
                );

        if (result.getModifiedCount() > 0) {

            log.warn(
                    "Reclaimed {} stuck webhook event(s) stale since before {} "
                            + "(likely a crash or timeout mid-processing)",
                    result.getModifiedCount(),
                    threshold
            );
        }
    }


    // ====================================================
    // UPDATE EVENT STATUS
    // ====================================================

    private void updateStatus(
            RazorpayWebhookEvent event,
            String status,
            String errorMessage
    ) {

        Update update =
                new Update()
                        .set(
                                "status",
                                status
                        );


        if ("PROCESSED".equals(
                status
        )) {

            update.set(
                    "processedAt",
                    LocalDateTime.now()
            );


            update.unset(
                    "errorMessage"
            );

        } else {

            update.set(
                    "errorMessage",
                    errorMessage
            );
        }


        mongoTemplate.updateFirst(
                new Query(
                        Criteria.where("_id")
                                .is(
                                        event.getId()
                                )
                ),
                update,
                RazorpayWebhookEvent.class
        );
    }


    // ====================================================
    // SANITIZE ERROR
    // ====================================================

    private String sanitizeError(
            String message
    ) {

        if (message == null ||
                message.isBlank()) {

            return "Webhook processing failed.";
        }


        String clean =
                message.trim();


        if (clean.length() > 1000) {

            clean =
                    clean.substring(
                            0,
                            1000
                    );
        }


        return clean;
    }
}
