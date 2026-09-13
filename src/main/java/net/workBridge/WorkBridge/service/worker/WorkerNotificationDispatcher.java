package net.workBridge.WorkBridge.service.worker;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.service.notification.mail.ServerToWorkerMail;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.service.notification.sms.SmsService;
import net.workBridge.WorkBridge.entity.worker.Worker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/*
 * Sends the "new request available" SMS + email to a matched
 * worker without making the user who just created the request
 * wait for it.
 *
 * This used to run inline inside the worker-matching loop in
 * ServiceRequestService — meaning creating a service request with,
 * say, 10 nearby workers meant 10 sequential Twilio calls and 10
 * sequential SMTP calls before the API could respond. Moved here,
 * as its own bean, specifically because @Async only works through
 * a real Spring proxy: calling this method from a different bean
 * (ServiceRequestService) makes it actually run on the
 * notificationExecutor pool from AsyncConfig; a method on the same
 * class calling itself would NOT go through the proxy and would
 * just run inline as if @Async wasn't there at all.
 */
@Service
@Slf4j
public class WorkerNotificationDispatcher {

    @Autowired
    private SmsService smsService;

    @Autowired
    private ServerToWorkerMail serverToWorkerMail;


    @Async("notificationExecutor")
    public void notifyWorkerOfNewRequest(
            Worker worker,
            ServiceRequest serviceRequest
    ) {

        try {

            if (worker.getPhoneNumber() != null) {

                smsService.sendSms(
                        worker.getPhoneNumber(),
                        "WorkBridge: a new service request is "
                                + "available near you. Check your "
                                + "email to view details and respond."
                );
            }

            serverToWorkerMail.sendMail(
                    serviceRequest,
                    worker
            );

        } catch (Exception exception) {

            // This runs on a background thread with nothing waiting
            // on its result, so there's no caller left to propagate
            // to — log with enough detail to actually debug it.
            log.error(
                    "Failed to notify worker userName={} about requestId={}",
                    worker.getUserName(),
                    serviceRequest.getId(),
                    exception
            );
        }
    }


    @Async("notificationExecutor")
    public void notifyQuotationAccepted(
            Worker worker,
            ServiceRequest request
    ) {

        try {

            boolean smsSent = false;

            if (worker != null && worker.getPhoneNumber() != null) {

                smsSent = smsService.sendSms(
                        worker.getPhoneNumber(),
                        "WorkBridge: your quotation was accepted! "
                                + "Check the app for job details."
                );
            }

            if (!smsSent) {

                serverToWorkerMail.sendAcceptedQuotation(
                        request
                );
            }

        } catch (Exception exception) {

            log.error(
                    "Failed to notify worker of accepted quotation, requestId={}",
                    request.getId(),
                    exception
            );
        }
    }


    @Async("notificationExecutor")
    public void notifyQuotationRejected(
            Worker worker,
            ServiceRequest request
    ) {

        try {

            boolean smsSent = false;

            if (worker != null && worker.getPhoneNumber() != null) {

                smsSent = smsService.sendSms(
                        worker.getPhoneNumber(),
                        "WorkBridge: your quotation was not accepted "
                                + "this time. Keep an eye out for new "
                                + "requests."
                );
            }

            if (!smsSent) {

                serverToWorkerMail.sendRejectedQuotation(
                        request
                );
            }

        } catch (Exception exception) {

            log.error(
                    "Failed to notify worker of rejected quotation, requestId={}",
                    request.getId(),
                    exception
            );
        }
    }


    @Async("notificationExecutor")
    public void notifyWorkerWelcome(Worker worker) {

        try {

            serverToWorkerMail.sendWelcomeEmail(worker);

        } catch (Exception exception) {

            log.error(
                    "Failed to send worker welcome email, userName={}",
                    worker.getUserName(),
                    exception
            );
        }
    }


    @Async("notificationExecutor")
    public void notifyWorkerPasswordReset(
            String email,
            String userName,
            String rawToken
    ) {

        try {

            serverToWorkerMail.sendPasswordReset(email, userName, rawToken);

        } catch (Exception exception) {

            log.error(
                    "Failed to send worker password reset email, userName={}",
                    userName,
                    exception
            );
        }
    }


    @Async("notificationExecutor")
    public void notifyWorkRejected(
            Worker worker,
            ServiceRequest request
    ) {

        try {

            boolean smsSent = false;

            if (worker != null && worker.getPhoneNumber() != null) {

                smsSent = smsService.sendSms(
                        worker.getPhoneNumber(),
                        "WorkBridge: the customer marked the completed "
                                + "work as unsatisfactory. Please check "
                                + "your email for details."
                );
            }

            if (!smsSent) {

                serverToWorkerMail.sendWorkRejectedMail(request);
            }

        } catch (Exception exception) {

            log.error(
                    "Failed to notify worker of rejected completion, requestId={}",
                    request.getId(),
                    exception
            );
        }
    }


    @Async("notificationExecutor")
    public void notifyPaymentSuccess(
            Worker worker,
            ServiceRequest request
    ) {

        try {

            boolean smsSent = false;

            if (worker != null && worker.getPhoneNumber() != null) {

                smsSent = smsService.sendSms(
                        worker.getPhoneNumber(),
                        "WorkBridge: payment received for your "
                                + "completed job. Funds are on "
                                + "their way to you."
                );
            }

            if (!smsSent) {

                serverToWorkerMail.sendPaymentSuccess(request);
            }

        } catch (Exception exception) {

            log.error(
                    "Failed to notify worker of payment success, requestId={}",
                    request.getId(),
                    exception
            );
        }
    }


    /*
     * Sent when RequestExpirationService auto-escalates a request to
     * DISPUTE because the customer never confirmed or rejected
     * completion within the response window. Kept to a short SMS,
     * same as notifyPaymentSuccess/notifyWorkRejected — there's
     * nothing actionable for the worker to do here besides wait, so
     * this is a status update rather than a call to action.
     */
    @Async("notificationExecutor")
    public void notifyDisputeOpened(
            Worker worker,
            ServiceRequest request
    ) {

        try {

            if (worker != null && worker.getPhoneNumber() != null) {

                smsService.sendSms(
                        worker.getPhoneNumber(),
                        "WorkBridge: the customer hasn't confirmed "
                                + "your completed job in time, so "
                                + "it's been flagged for our team to "
                                + "review. We'll update you soon."
                );
            }

        } catch (Exception exception) {

            log.error(
                    "Failed to notify worker of dispute escalation, requestId={}",
                    request.getId(),
                    exception
            );
        }
    }
}
