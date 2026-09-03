package net.workBridge.WorkBridge.service.notification.mail;

import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.repository.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import net.workBridge.WorkBridge.entity.request.CompletionConfirmation;
import net.workBridge.WorkBridge.repository.request.CompletionConfirmationRepository;

import java.time.LocalDateTime;
import java.util.UUID;
import net.workBridge.WorkBridge.entity.worker.Worker;

@Service
@Slf4j
public class ServerToUserMail {

    @Autowired
    private CompletionConfirmationRepository
            completionConfirmationRepository;

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private UserRepository userRepository;


    // ====================================================
    // APPLICATION BASE URL
    // ====================================================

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

    public void sendWelcomeEmail(User user) {

        if (user == null || user.getEmail() == null || user.getEmail().isBlank()) {
            return;
        }

        try {

            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(user.getEmail());
            helper.setSubject("Welcome to WorkBridge");

            String html = """
                    <!DOCTYPE html>
                    <html>
                    <body style="margin:0; font-family:Arial,sans-serif; background:#ECEFEC; padding:32px 16px;">
                        <div style="max-width:480px; margin:0 auto; background:#FFFFFF; border:1px solid #DADFDC; border-radius:12px; padding:32px;">
                            <p style="font-weight:700; font-size:20px; color:#1B2420; margin:0 0 20px;">WorkBridge</p>
                            <h1 style="font-size:22px; color:#1B2420; margin:0 0 12px;">Welcome, %s</h1>
                            <p style="color:#5B6663; font-size:15px; line-height:1.6;">
                                Your account is set up. You can now request services from
                                verified workers near you, track requests in real time, and
                                pay securely once the job is done.
                            </p>
                            <p style="color:#5B6663; font-size:13px; margin-top:24px;">
                                If you didn't create this account, contact WorkBridge support.
                            </p>
                        </div>
                    </body>
                    </html>
                    """.formatted(user.getUserName());

            helper.setText(html, true);

            mailSender.send(message);

        } catch (Exception exception) {

            // A failed welcome email should never fail the signup
            // that already succeeded — log it and move on, unlike
            // sendWorkStartOtp below, where the caller genuinely
            // needs to know delivery failed.
            log.error(
                    "Failed to send welcome email to userName={}",
                    user.getUserName(),
                    exception
            );
        }
    }


    // ====================================================
    // SEND QUOTATION
    // ====================================================

    public void sendQuotation(
            ServiceRequest request
    ) {

        if (request == null) {

            throw new IllegalArgumentException(
                    "Service request cannot be null."
            );
        }


        User user =
                userRepository.findByUserName(
                        request.getUserName()
                );


        if (user == null) {

            throw new RuntimeException(
                    "User not found."
            );
        }


        if (user.getEmail() == null ||
                user.getEmail().isBlank()) {

            throw new RuntimeException(
                    "User email is not available."
            );
        }


        if (request.getFinalPrice() == null ||
                request.getFinalPrice() <= 0) {

            throw new IllegalArgumentException(
                    "Final quotation price is invalid."
            );
        }


        try {

            String acceptLink =
                    baseUrl
                            + "/quotation/accept?requestId="
                            + request.getId()
                            .toHexString();


            String rejectLink =
                    baseUrl
                            + "/quotation/reject?requestId="
                            + request.getId()
                            .toHexString();


            MimeMessage message =
                    mailSender.createMimeMessage();


            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            message,
                            true,
                            "UTF-8"
                    );


            helper.setTo(
                    user.getEmail()
            );


            helper.setSubject(
                    "WorkBridge Quotation"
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
                        max-width:700px;
                        margin:auto;
                        background:white;
                        padding:30px;
                        border-radius:12px;
                        box-shadow:0 0 12px rgba(0,0,0,.15);
                    ">
                    
                    <h2 style="color:#0d6efd;">
                        WorkBridge
                    </h2>
                    
                    <hr>
                    
                    <h3>
                        Your quotation is ready
                    </h3>
                    
                    <p>
                        <b>Service :</b>
                        %s
                    </p>
                    
                    <p>
                        <b>Description :</b>
                        %s
                    </p>
                    
                    <p>
                        <b>Worker Price :</b>
                        ₹ %.2f
                    </p>
                    
                    <p>
                        <b>Platform Charge :</b>
                        ₹ %.2f
                    </p>
                    
                    <p>
                        <b>Total Amount :</b>
                        ₹ %.2f
                    </p>
                    
                    <br>
                    
                    <a href="%s"
                    style="
                        background:#28a745;
                        padding:15px 25px;
                        color:white;
                        text-decoration:none;
                        border-radius:8px;
                        font-size:18px;
                        margin-right:15px;
                    ">
                        Accept
                    </a>
                    
                    <a href="%s"
                    style="
                        background:#dc3545;
                        padding:15px 25px;
                        color:white;
                        text-decoration:none;
                        border-radius:8px;
                        font-size:18px;
                    ">
                        Reject
                    </a>
                    
                    <br><br>
                    
                    <p style="
                        color:gray;
                        font-size:14px;
                    ">
                        Please respond as soon as possible.
                    </p>
                    
                    </div>
                    
                    </body>
                    
                    </html>
                    """.formatted(
                    request.getServiceName(),
                    request.getDescription(),
                    request.getWorkerPrice(),
                    request.getPlatformCharge(),
                    request.getFinalPrice(),
                    acceptLink,
                    rejectLink
            );


            helper.setText(
                    html,
                    true
            );


            mailSender.send(message);

        } catch (Exception exception) {

            throw new RuntimeException(
                    "Unable to send quotation email.",
                    exception
            );
        }
    }


    // ====================================================
    // SEND WORK START OTP
    // ====================================================

    public void sendWorkStartOtp(
            ServiceRequest request,
            String otp
    ) {

        if (request == null) {

            throw new IllegalArgumentException(
                    "Service request cannot be null."
            );
        }


        if (otp == null ||
                otp.isBlank()) {

            throw new IllegalArgumentException(
                    "OTP cannot be empty."
            );
        }


        User user =
                userRepository.findByUserName(
                        request.getUserName()
                );


        if (user == null) {

            throw new RuntimeException(
                    "User not found."
            );
        }


        if (user.getEmail() == null ||
                user.getEmail().isBlank()) {

            throw new RuntimeException(
                    "User email is not available."
            );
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
                    user.getEmail()
            );


            helper.setSubject(
                    "WorkBridge - Worker Arrival Verification OTP"
            );


            String html = """
                    <!DOCTYPE html>
                    <html>
                    
                    <body style="
                        margin:0;
                        font-family:Arial,sans-serif;
                        background:#f4f7fb;
                        padding:30px;
                    ">
                    
                    <div style="
                        max-width:650px;
                        margin:auto;
                        background:white;
                        padding:35px;
                        border-radius:16px;
                        box-shadow:0 10px 30px rgba(0,0,0,0.12);
                    ">
                    
                    <h2 style="
                        color:#0d6efd;
                        margin-bottom:5px;
                    ">
                        WorkBridge
                    </h2>
                    
                    <p style="color:#777;">
                        Worker Arrival Verification
                    </p>
                    
                    <hr style="
                        border:none;
                        border-top:1px solid #e5e5e5;
                    ">
                    
                    <h3>
                        Your worker has arrived
                    </h3>
                    
                    <p>
                        The worker assigned to your
                        <b>%s</b> request has requested
                        the work-start verification code.
                    </p>
                    
                    <div style="
                        background:#eef5ff;
                        border:2px dashed #0d6efd;
                        border-radius:12px;
                        padding:25px;
                        text-align:center;
                        margin:25px 0;
                    ">
                    
                    <p style="
                        margin:0;
                        color:#555;
                    ">
                        Verification OTP
                    </p>
                    
                    <div style="
                        font-size:38px;
                        font-weight:bold;
                        letter-spacing:10px;
                        color:#0d6efd;
                        margin-top:10px;
                    ">
                        %s
                    </div>
                    
                    </div>
                    
                    <p style="
                        color:#dc3545;
                        font-weight:bold;
                    ">
                        Share this OTP only after confirming
                        that the worker has reached your location.
                    </p>
                    
                    <p>
                        This OTP is valid for 10 minutes.
                    </p>
                    
                    <p style="
                        color:#777;
                        font-size:13px;
                        margin-top:30px;
                    ">
                        Do not share this OTP before
                        the worker arrives.
                    </p>
                    
                    </div>
                    
                    </body>
                    </html>
                    """.formatted(
                    request.getServiceName(),
                    otp
            );


            helper.setText(
                    html,
                    true
            );


            mailSender.send(message);

        } catch (Exception exception) {

            throw new RuntimeException(
                    "Unable to send OTP email.",
                    exception
            );
        }
    }


    // ====================================================
    // SEND COMPLETION CONFIRMATION
    // ====================================================

    public void sendCompletionConfirmation(
            ServiceRequest request
    ) {

        if (request == null) {

            throw new IllegalArgumentException(
                    "Service request cannot be null."
            );
        }


        User user =
                userRepository.findByUserName(
                        request.getUserName()
                );


        if (user == null) {

            throw new RuntimeException(
                    "User not found."
            );
        }


        if (user.getEmail() == null ||
                user.getEmail().isBlank()) {

            throw new RuntimeException(
                    "User email is not available."
            );
        }


        CompletionConfirmation confirmation =
                new CompletionConfirmation();


        String token =
                java.util.UUID
                        .randomUUID()
                        .toString();


        LocalDateTime now =
                LocalDateTime.now();


        confirmation.setToken(
                token
        );

        confirmation.setServiceRequestId(
                request.getId()
        );

        confirmation.setUserName(
                request.getUserName()
        );

        confirmation.setCreatedAt(
                now
        );

        confirmation.setExpiresAt(
                now.plusHours(24)
        );

        confirmation.setUsed(false);


        completionConfirmationRepository.save(
                confirmation
        );


        try {

            String yesLink =
                    baseUrl
                            + "/completion/yes?token="
                            + token;


            String noLink =
                    baseUrl
                            + "/completion/no?token="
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
                    user.getEmail()
            );


            helper.setSubject(
                    "WorkBridge - Work Completion Confirmation"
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
                        max-width:700px;
                        margin:auto;
                        background:white;
                        padding:30px;
                        border-radius:12px;
                        box-shadow:0 0 15px rgba(0,0,0,.15);
                    ">
                    
                    <h2 style="color:#0d6efd;">
                        WorkBridge
                    </h2>
                    
                    <hr>
                    
                    <h3 style="color:#28a745;">
                        Worker marked your service as completed
                    </h3>
                    
                    <p>
                        <b>Service :</b>
                        %s
                    </p>
                    
                    <p>
                        <b>Description :</b>
                        %s
                    </p>
                    
                    <p>
                        Your worker has informed us that the
                        work is finished.
                    </p>
                    
                    <p>
                        Please confirm whether the work
                        has actually been completed.
                    </p>
                    
                    <br>
                    
                    <a href="%s"
                    style="
                        background:#28a745;
                        color:white;
                        padding:15px 30px;
                        text-decoration:none;
                        border-radius:8px;
                        font-size:18px;
                        margin-right:20px;
                        font-weight:bold;
                    ">
                        YES
                    </a>
                    
                    <a href="%s"
                    style="
                        background:#dc3545;
                        color:white;
                        padding:15px 30px;
                        text-decoration:none;
                        border-radius:8px;
                        font-size:18px;
                        font-weight:bold;
                    ">
                        NO
                    </a>
                    
                    <br><br>
                    
                    <p style="
                        font-size:14px;
                        color:gray;
                    ">
                        This link is valid for 24 hours and can
                        only be used once.
                    </p>
                    
                    </div>
                    
                    </body>
                    
                    </html>
                    """.formatted(
                    request.getServiceName(),
                    request.getDescription(),
                    yesLink,
                    noLink
            );


            helper.setText(
                    html,
                    true
            );


            mailSender.send(message);

        } catch (Exception exception) {

            confirmation.setUsed(true);
            confirmation.setUsedAt(
                    LocalDateTime.now()
            );

            completionConfirmationRepository.save(
                    confirmation
            );


            throw new RuntimeException(
                    "Unable to send completion confirmation email.",
                    exception
            );
        }
    }
}
