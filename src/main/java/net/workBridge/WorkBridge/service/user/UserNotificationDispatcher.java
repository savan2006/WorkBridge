package net.workBridge.WorkBridge.service.user;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.service.notification.mail.ServerToUserMail;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.service.notification.sms.SmsService;
import net.workBridge.WorkBridge.entity.user.User;
import org.springframework.beans.factory.annotation.Autowired;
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
}
