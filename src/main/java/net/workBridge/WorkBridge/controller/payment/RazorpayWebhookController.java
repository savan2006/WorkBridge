package net.workBridge.WorkBridge.controller.payment;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.service.payment.RazorpayWebhookService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/webhooks/razorpay")
@Slf4j
public class RazorpayWebhookController {

    private final RazorpayWebhookService webhookService;


    public RazorpayWebhookController(
            RazorpayWebhookService webhookService
    ) {
        this.webhookService =
                webhookService;
    }


    // ====================================================
    // RAZORPAY WEBHOOK
    // ====================================================

    @PostMapping
    public ResponseEntity<Void> receiveWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(
                    value = "X-Razorpay-Signature",
                    required = false
            ) String signature,
            @RequestHeader(
                    value = "x-razorpay-event-id",
                    required = false
            ) String eventId,
            @RequestHeader(
                    value = "x-razorpay-event-name",
                    required = false
            ) String eventType
    ) {

        try {

            webhookService.receiveWebhook(
                    rawPayload,
                    signature,
                    eventId,
                    eventType
            );


            log.info(
                    "Razorpay webhook accepted: eventId={}, eventType={}",
                    eventId,
                    eventType
            );


            /*
             * The event is now safely verified and persisted.
             *
             * Do not perform payment processing, email sending,
             * gateway API calls, or MongoDB business updates here.
             *
             * The asynchronous processor will handle the stored event.
             */
            return ResponseEntity.ok()
                    .build();


        } catch (SecurityException exception) {

            /*
             * Signature failure means the event was not authenticated.
             * Worth a WARN, not just a 401 — a burst of these could
             * mean someone is probing this endpoint with forged
             * webhook calls, not just a misconfigured secret.
             */
            log.warn(
                    "Razorpay webhook REJECTED (signature invalid): eventId={}, eventType={}",
                    eventId,
                    eventType
            );

            return ResponseEntity
                    .status(
                            HttpStatus.UNAUTHORIZED
                    )
                    .build();


        } catch (IllegalArgumentException exception) {

            log.warn(
                    "Razorpay webhook rejected (malformed payload): eventId={}, eventType={}, reason={}",
                    eventId,
                    eventType,
                    exception.getMessage()
            );

            return ResponseEntity
                    .badRequest()
                    .build();


        } catch (Exception exception) {

            /*
             * A server-side failure should be a non-2xx response so
             * Razorpay can retry the webhook.
             */
            log.error(
                    "Razorpay webhook processing failed: eventId={}, eventType={}",
                    eventId,
                    eventType,
                    exception
            );

            return ResponseEntity
                    .status(
                            HttpStatus.INTERNAL_SERVER_ERROR
                    )
                    .build();
        }
    }
}
