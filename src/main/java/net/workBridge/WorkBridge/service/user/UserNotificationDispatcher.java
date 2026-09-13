package net.workBridge.WorkBridge.service.user;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.service.notification.mail.ServerToUserMail;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.service.notification.sms.SmsService;
import net.workBridge.WorkBridge.entity.user.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/*
 * User-facing counterpart to WorkerNotificationDispatcher — same
 * reasoning applies: these must be called from a different bean
 * than the caller, or @Async silently does nothing (no proxy on a
 * same-class call). Covers login alerts, welcome emails, and
 * password reset emails; arrival-OTP stays where it is and stays
 * synchronous — see the comment in WorkerJobService for why that
 * one specifically can't be fire-and-forget.
 */
@Service
@Slf4j
public class UserNotificationDispatcher {

    @Autowired
    private SmsService smsService;

    @Autowired
    private ServerToUserMail serverToUserMail;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;


    @Async("notificationExecutor")
    public void notifyLogin(String phoneNumber, String userName) {

        try {

            if (phoneNumber != null) {

                smsService.sendSms(
                        phoneNumber,
                        "WorkBridge: new login to your account "
                                + "just now. Wasn't you? Reset your "
                                + "password right away."
                );
            }

        } catch (Exception exception) {

            log.error(
                    "Failed to send login SMS, userName={}",
                    userName,
                    exception
            );
        }
    }


    @Async("notificationExecutor")
    public void notifyUserWelcome(User user) {

        try {

            serverToUserMail.sendWelcomeEmail(user);

        } catch (Exception exception) {

            log.error(
                    "Failed to send user welcome email, userName={}",
                    user.getUserName(),
                    exception
            );
        }
    }


    @Async("notificationExecutor")
    public void notifyUserPasswordReset(
            String email,
            String userName,
            String rawToken
    ) {

        try {

            serverToUserMail.sendPasswordReset(email, userName, rawToken);

        } catch (Exception exception) {

            log.error(
                    "Failed to send user password reset email, userName={}",
                    userName,
                    exception
            );
        }
    }


    @Async("notificationExecutor")
    public void notifyCompletionConfirmation(ServiceRequest request) {

        try {

            serverToUserMail.sendCompletionConfirmation(request);

        } catch (Exception exception) {

            log.error(
                    "Failed to send completion confirmation email, requestId={}",
                    request.getId(),
                    exception
            );
        }
    }


    @Async("notificationExecutor")
    public void notifyRatingNudge(User user) {

        try {

            if (user != null && user.getPhoneNumber() != null) {

                smsService.sendSms(
                        user.getPhoneNumber(),
                        "WorkBridge: your job is complete! Got a "
                                + "minute to rate your worker? It "
                                + "helps other users choose well."
                );
            }

        } catch (Exception exception) {

            log.error(
                    "Failed to send rating nudge SMS, userName={}",
                    user != null ? user.getUserName() : "unknown",
                    exception
            );
        }
    }


    @Async("notificationExecutor")
    public void notifyQuotationSent(ServiceRequest request) {

        try {

            serverToUserMail.sendQuotation(request);

        } catch (Exception exception) {

            log.error(
                    "Failed to send quotation email, requestId={}",
                    request.getId(),
                    exception
            );
        }
    }


    /*
     * Sent when RequestExpirationService auto-escalates a request to
     * DISPUTE because neither "confirm" nor "reject" was clicked
     * within the response window. This is the honest alternative to
     * silently auto-charging the customer: there's no payment method
     * on file to charge without their action, so this just makes
     * sure they know the clock ran out and an admin is now involved
     * rather than the request just quietly vanishing from their view.
     */
    @Async("notificationExecutor")
    public void notifyDisputeOpened(
            User user,
            ServiceRequest request
    ) {

        try {

            if (user != null && user.getPhoneNumber() != null) {

                smsService.sendSms(
                        user.getPhoneNumber(),
                        "WorkBridge: we didn't hear back on whether "
                                + "your recent service was completed, "
                                + "so it's been flagged for our team "
                                + "to review. We'll be in touch."
                );
            }

        } catch (Exception exception) {

            log.error(
                    "Failed to notify user of dispute escalation, requestId={}",
                    request.getId(),
                    exception
            );
        }
    }


    /*
     * Sent when an admin resolves a dispute by deciding the customer
     * does owe payment, sending the request back to PAYMENT_PENDING.
     * This re-uses the exact same real /payment/checkout flow as a
     * normal completion — nothing about payment is fabricated here,
     * the customer still has to actually pay through Razorpay.
     */
    @Async("notificationExecutor")
    public void notifyPaymentRequiredAfterDispute(
            User user,
            ServiceRequest request
    ) {

        try {

            if (user != null && user.getPhoneNumber() != null) {

                String paymentLink =
                        baseUrl
                                + "/payment/checkout?requestId="
                                + request.getId()
                                        .toHexString();

                smsService.sendSms(
                        user.getPhoneNumber(),
                        "WorkBridge: after review, payment for your "
                                + "recent service is due. Pay here: "
                                + paymentLink
                );
            }

        } catch (Exception exception) {

            log.error(
                    "Failed to notify user of payment required after dispute, requestId={}",
                    request.getId(),
                    exception
            );
        }
    }
}
