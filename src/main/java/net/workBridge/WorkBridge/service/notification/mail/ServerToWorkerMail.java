package net.workBridge.WorkBridge.service.notification.mail;

import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.entity.worker.WorkerNotification;
import net.workBridge.WorkBridge.entity.worker.enums.WorkerNotificationStatus;
import net.workBridge.WorkBridge.repository.worker.WorkerNotificationRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import net.workBridge.WorkBridge.entity.payment.Payment;

@Service
@Slf4j
public class ServerToWorkerMail {

    @Autowired
    private WorkerNotificationRepository
            workerNotificationRepository;

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private JavaMailSender mailSender;


    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;


    // ====================================================
    // SEND PASSWORD RESET
    // ====================================================

    public void sendPasswordReset(
            String toEmail,
            String userName,
            String rawToken
    ) {

        if (toEmail == null || toEmail.isBlank()) {
            throw new IllegalArgumentException("Recipient email is required.");
        }

        try {

            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(toEmail);
            helper.setSubject("WorkBridge - Reset your password");

            String resetLink =
                    baseUrl + "/auth/reset-password?token=" + rawToken;

            String html = """
                    <!DOCTYPE html>
                    <html>
                    <body style="margin:0; font-family:Arial,sans-serif; background:#ECEFEC; padding:32px 16px;">
                        <div style="max-width:480px; margin:0 auto; background:#FFFFFF; border:1px solid #DADFDC; border-radius:12px; padding:32px;">
                            <p style="font-weight:700; font-size:20px; color:#1B2420; margin:0 0 20px;">WorkBridge</p>
                            <h1 style="font-size:22px; color:#1B2420; margin:0 0 12px;">Reset your password</h1>
                            <p style="color:#5B6663; font-size:15px; line-height:1.6;">
                                We received a request to reset the password for %s.
                                This link is valid for 60 minutes and can only be used once.
                                If you didn't request this, you can safely ignore this email.
                            </p>
                            <p style="margin:28px 0;">
                                <a href="%s" style="background:#D98E04; color:#1B2420; text-decoration:none; font-weight:600; padding:12px 24px; border-radius:8px; display:inline-block;">
                                    Reset password
                                </a>
                            </p>
                            <p style="color:#5B6663; font-size:13px;">
                                Or paste this link into your browser: %s
                            </p>
                        </div>
                    </body>
                    </html>
                    """.formatted(userName, resetLink, resetLink);

            helper.setText(html, true);

            mailSender.send(message);

        } catch (Exception exception) {

            throw new RuntimeException(
                    "Failed to send password reset email.",
                    exception
            );
        }
    }


    // ====================================================
    // SEND WELCOME EMAIL
    // ====================================================

    public void sendWelcomeEmail(Worker worker) {

        if (worker == null || worker.getEmail() == null || worker.getEmail().isBlank()) {
            return;
        }

        try {

            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(worker.getEmail());
            helper.setSubject("Welcome to WorkBridge");

            String html = """
                    <!DOCTYPE html>
                    <html>
                    <body style="margin:0; font-family:Arial,sans-serif; background:#ECEFEC; padding:32px 16px;">
                        <div style="max-width:480px; margin:0 auto; background:#FFFFFF; border:1px solid #DADFDC; border-radius:12px; padding:32px;">
                            <p style="font-weight:700; font-size:20px; color:#1B2420; margin:0 0 20px;">WorkBridge</p>
                            <h1 style="font-size:22px; color:#1B2420; margin:0 0 12px;">Welcome, %s</h1>
                            <p style="color:#5B6663; font-size:15px; line-height:1.6;">
                                Your worker account is set up. An admin will verify your
                                profile before you start receiving job requests — this
                                usually doesn't take long. You'll be notified as soon as
                                you're verified and can go available.
                            </p>
                            <p style="color:#5B6663; font-size:13px; margin-top:24px;">
                                If you didn't create this account, contact WorkBridge support.
                            </p>
                        </div>
                    </body>
                    </html>
                    """.formatted(worker.getUserName());

            helper.setText(html, true);

            mailSender.send(message);

        } catch (Exception exception) {

            log.error(
                    "Failed to send welcome email to userName={}",
                    worker.getUserName(),
                    exception
            );
        }
    }


    // ====================================================
    // SEND NEW WORK REQUEST
    // ====================================================

    public void sendMail(
            ServiceRequest serviceRequest,
            Worker worker
    ) {

        if (serviceRequest == null) {

            throw new IllegalArgumentException(
                    "Service request cannot be null."
            );
        }


        if (worker == null) {

            throw new IllegalArgumentException(
                    "Worker cannot be null."
            );
        }


        if (worker.getEmail() == null ||
                worker.getEmail().isBlank()) {

            throw new RuntimeException(
                    "Worker email is not available."
            );
        }


        String token =
                UUID.randomUUID().toString();


        WorkerNotification notification =
                new WorkerNotification();


        notification.setServiceRequestId(
                serviceRequest.getId()
        );

        notification.setWorkerId(
                worker.getId()
        );

        notification.setToken(
                token
        );

        notification.setStatus(
                WorkerNotificationStatus.SENT
        );

        notification.setSentAt(
                LocalDateTime.now()
        );


        workerNotificationRepository.save(
                notification
        );


        try {

            String acceptLink =
                    baseUrl
                            + "/request/accept?token="
                            + token;


            MimeMessage message =
                    mailSender.createMimeMessage();


            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            message,
                            true,
                            "UTF-8"
                    );


            helper.setTo(
                    worker.getEmail()
            );


            helper.setSubject(
                    "New WorkBridge Service Request"
            );


            String html = """
                    <!DOCTYPE html>
                    <html>
                    
                    <body style="
                        font-family:Arial;
                        background:#f4f4f4;
                        padding:30px;
                    ">
                    
                    <div style="
                        max-width:650px;
                        margin:auto;
                        background:white;
                        padding:30px;
                        border-radius:10px;
                        box-shadow:0 0 12px rgba(0,0,0,.15);
                    ">
                    
                    <h2 style="color:#0d6efd;">
                        WorkBridge
                    </h2>
                    
                    <hr>
                    
                    <h3>
                        New Service Request
                    </h3>
                    
                    <p>
                        <b>Customer :</b>
                        %s
                    </p>
                    
                    <p>
                        <b>Service :</b>
                        %s
                    </p>
                    
                    <p>
                        <b>Description :</b>
                        %s
                    </p>
                    
                    <br>
                    
                    <a href="%s"
                    style="
                        background:#28a745;
                        color:white;
                        padding:15px 25px;
                        text-decoration:none;
                        border-radius:6px;
                        font-size:18px;
                        font-weight:bold;
                    ">
                        Accept Job
                    </a>
                    
                    <br><br>
                    
                    <p style="
                        color:gray;
                        font-size:13px;
                    ">
                        If another eligible worker accepts first,
                        this link automatically becomes invalid.
                    </p>
                    
                    </div>
                    
                    </body>
                    
                    </html>
                    """.formatted(
                    serviceRequest.getUserName(),
                    serviceRequest.getServiceName(),
                    serviceRequest.getDescription(),
                    acceptLink
            );


            helper.setText(
                    html,
                    true
            );


            mailSender.send(message);

        } catch (Exception exception) {

            // Email failed, so the notification must not remain
            // in SENT state.

            notification.setStatus(
                    WorkerNotificationStatus.EXPIRED
            );

            workerNotificationRepository.save(
                    notification
            );


            throw new RuntimeException(
                    "Unable to send worker notification email.",
                    exception
            );
        }
    }


    // ====================================================
    // USER ACCEPTED QUOTATION
    // ====================================================

    public void sendAcceptedQuotation(
            ServiceRequest request
    ) {

        Worker worker =
                workerRepository
                        .findById(
                                request.getAcceptedWorkerId()
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Worker not found."
                                )
                        );


        try {

            MimeMessage message =
                    mailSender.createMimeMessage();


            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            message,
                            true,
                            "UTF-8"
                    );


            helper.setTo(
                    worker.getEmail()
            );


            helper.setSubject(
                    "WorkBridge - Quotation Accepted"
            );


            String html = """
                    <!DOCTYPE html>
                    <html>
                    
                    <body style="
                        font-family:Arial;
                        background:#f4f4f4;
                        padding:30px;
                    ">
                    
                    <div style="
                        max-width:650px;
                        margin:auto;
                        background:white;
                        padding:30px;
                        border-radius:10px;
                        box-shadow:0 0 10px rgba(0,0,0,.1);
                    ">
                    
                    <h2 style="color:#28a745;">
                        Congratulations 🎉
                    </h2>
                    
                    <hr>
                    
                    <p>
                        The customer has accepted your quotation.
                    </p>
                    
                    <p>
                        <b>Customer :</b>
                        %s
                    </p>
                    
                    <p>
                        <b>Service :</b>
                        %s
                    </p>
                    
                    <p>
                        <b>Quoted Price :</b>
                        ₹ %.2f
                    </p>
                    
                    <p>
                        You can now contact the customer
                        and start the work.
                    </p>
                    
                    </div>
                    
                    </body>
                    
                    </html>
                    """.formatted(
                    request.getUserName(),
                    request.getServiceName(),
                    request.getWorkerPrice()
            );


            helper.setText(
                    html,
                    true
            );


            mailSender.send(message);

        } catch (Exception exception) {

            throw new RuntimeException(
                    "Unable to send quotation accepted email.",
                    exception
            );
        }
    }


    // ====================================================
    // USER REJECTED QUOTATION
    // ====================================================

    public void sendRejectedQuotation(
            ServiceRequest request
    ) {

        Worker worker =
                workerRepository
                        .findById(
                                request.getAcceptedWorkerId()
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Worker not found."
                                )
                        );


        try {

            MimeMessage message =
                    mailSender.createMimeMessage();


            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            message,
                            true,
                            "UTF-8"
                    );


            helper.setTo(
                    worker.getEmail()
            );


            helper.setSubject(
                    "WorkBridge - Quotation Rejected"
            );


            String html = """
                    <!DOCTYPE html>
                    <html>
                    
                    <body style="
                        font-family:Arial;
                        background:#f4f4f4;
                        padding:30px;
                    ">
                    
                    <div style="
                        max-width:650px;
                        margin:auto;
                        background:white;
                        padding:30px;
                        border-radius:10px;
                        box-shadow:0 0 10px rgba(0,0,0,.1);
                    ">
                    
                    <h2 style="color:#dc3545;">
                        Quotation Rejected
                    </h2>
                    
                    <hr>
                    
                    <p>
                        Unfortunately, the customer rejected
                        your quotation.
                    </p>
                    
                    <p>
                        <b>Customer :</b>
                        %s
                    </p>
                    
                    <p>
                        <b>Service :</b>
                        %s
                    </p>
                    
                    <p>
                        You are now available for new work requests.
                    </p>
                    
                    </div>
                    
                    </body>
                    
                    </html>
                    """.formatted(
                    request.getUserName(),
                    request.getServiceName()
            );


            helper.setText(
                    html,
                    true
            );


            mailSender.send(message);

        } catch (Exception exception) {

            throw new RuntimeException(
                    "Unable to send quotation rejection email.",
                    exception
            );
        }
    }


    // ====================================================
    // CUSTOMER REJECTED COMPLETION
    // ====================================================

    public void sendWorkRejectedMail(
            ServiceRequest request
    ) {

        Worker worker =
                workerRepository
                        .findById(
                                request.getAcceptedWorkerId()
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Worker not found."
                                )
                        );


        try {

            MimeMessage message =
                    mailSender.createMimeMessage();


            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            message,
                            true,
                            "UTF-8"
                    );


            helper.setTo(
                    worker.getEmail()
            );


            helper.setSubject(
                    "WorkBridge - Customer Rejected Completion"
            );


            String html = """
                    <!DOCTYPE html>
                    <html>
                    
                    <body style="
                        font-family:Arial;
                        background:#f5f5f5;
                        padding:30px;
                    ">
                    
                    <div style="
                        max-width:650px;
                        margin:auto;
                        background:white;
                        padding:30px;
                        border-radius:10px;
                        box-shadow:0 0 10px rgba(0,0,0,.15);
                    ">
                    
                    <h2 style="color:#dc3545;">
                        Work Not Completed
                    </h2>
                    
                    <hr>
                    
                    <p>
                        The customer reported that the work
                        is not completed.
                    </p>
                    
                    <p>
                        <b>Customer :</b>
                        %s
                    </p>
                    
                    <p>
                        <b>Service :</b>
                        %s
                    </p>
                    
                    <p>
                        Please contact the customer and complete
                        the remaining work.
                    </p>
                    
                    </div>
                    
                    </body>
                    
                    </html>
                    """.formatted(
                    request.getUserName(),
                    request.getServiceName()
            );


            helper.setText(
                    html,
                    true
            );


            mailSender.send(message);

        } catch (Exception exception) {

            throw new RuntimeException(
                    "Unable to send work-rejected email.",
                    exception
            );
        }
    }


    // ====================================================
    // SEND PAYMENT SUCCESS
    // ====================================================

    public void sendPaymentSuccess(
            ServiceRequest request
    ) {

        if (request == null ||
                request.getAcceptedWorkerId() == null) {

            return;
        }


        Worker worker =
                workerRepository
                        .findById(
                                request.getAcceptedWorkerId()
                        )
                        .orElse(null);


        if (worker == null) {

            return;
        }


        try {

            MimeMessage message =
                    mailSender.createMimeMessage();


            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            message,
                            true,
                            "UTF-8"
                    );


            helper.setTo(
                    worker.getEmail()
            );


            helper.setSubject(
                    "Payment Received - WorkBridge"
            );


            String html = """
                    <!DOCTYPE html>
                    <html>
                    
                    <body style="
                        font-family:Arial;
                        background:#f4f4f4;
                        padding:30px;
                    ">
                    
                    <div style="
                        max-width:650px;
                        margin:auto;
                        background:white;
                        padding:30px;
                        border-radius:12px;
                        box-shadow:0 0 12px rgba(0,0,0,.15);
                    ">
                    
                    <h2 style="color:#198754;">
                        Payment Received
                    </h2>
                    
                    <hr>
                    
                    <p>
                        Congratulations!
                    </p>
                    
                    <p>
                        The customer has successfully completed
                        the payment.
                    </p>
                    
                    <p>
                        <b>Customer :</b>
                        %s
                    </p>
                    
                    <p>
                        <b>Service :</b>
                        %s
                    </p>
                    
                    <p>
                        <b>Amount Paid :</b>
                        ₹ %.2f
                    </p>
                    
                    <p>
                        Thank you for providing your service
                        through WorkBridge.
                    </p>
                    
                    </div>
                    
                    </body>
                    
                    </html>
                    """.formatted(
                    request.getUserName(),
                    request.getServiceName(),
                    request.getFinalPrice()
            );


            helper.setText(
                    html,
                    true
            );


            mailSender.send(message);

        } catch (Exception exception) {

            throw new RuntimeException(
                    "Unable to send payment-success email.",
                    exception
            );
        }
    }
}
