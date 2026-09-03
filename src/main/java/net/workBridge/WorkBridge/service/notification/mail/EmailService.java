package net.workBridge.WorkBridge.service.notification.mail;

import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@Slf4j
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;


    public boolean sendEmail(String to, String subject, String body) {
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setTo(to);
            mail.setSubject(subject);
            mail.setText(body);
            mailSender.send(mail);
            return true;
        } catch (Exception e) {
            log.error("Exception while sendEmail to={}", to, e);
            return false;
        }
    }


    /**
     * Sends an email with one or more file attachments.
     *
     * attachments maps a display filename to its raw bytes (e.g.
     * "revenue-report.csv" -> the CSV content as UTF-8 bytes).
     * Returns true if the send succeeded, false otherwise, so
     * callers that need to react to a failure (like the scheduled
     * admin report) can do so without a try/catch of their own.
     */
    public boolean sendEmailWithAttachments(
            String to,
            String subject,
            String body,
            Map<String, byte[]> attachments
    ) {
        try {
            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    true,
                    "UTF-8"
            );

            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body);

            for (Map.Entry<String, byte[]> attachment : attachments.entrySet()) {
                helper.addAttachment(
                        attachment.getKey(),
                        new ByteArrayResource(attachment.getValue())
                );
            }

            mailSender.send(message);
            return true;

        } catch (Exception e) {
            log.error("Exception while sendEmailWithAttachments to={}", to, e);
            return false;
        }
    }

}
