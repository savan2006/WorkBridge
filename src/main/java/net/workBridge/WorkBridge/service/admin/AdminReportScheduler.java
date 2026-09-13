package net.workBridge.WorkBridge.service.admin;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.service.analytics.admin.AdminReportService;
import net.workBridge.WorkBridge.service.notification.mail.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/*
 * Sends the periodic business report to admin/CEO automatically.
 *
 * @EnableScheduling was already turned on in SchedulingConfig, but
 * nothing actually used it — this is the first real scheduled
 * business job in the app. It reuses the 7 report methods already
 * built in AdminReportService rather than generating anything new;
 * this class is just the "run on a timer and email the result" part
 * that was missing.
 */
@Service
@Slf4j
public class AdminReportScheduler {

    @Autowired
    private AdminReportService adminReportService;

    @Autowired
    private EmailService emailService;

    @Value("${workbridge.admin-report.recipient-emails:}")
    private String recipientEmailsRaw;


    @Scheduled(cron = "${workbridge.admin-report.cron}")
    public void sendPeriodicAdminReport() {

        String[] recipients = parseRecipients(recipientEmailsRaw);

        if (recipients.length == 0) {

            /*
             * No recipient configured yet — this is expected on a
             * fresh deployment before WORKBRIDGE_ADMIN_REPORT_EMAILS
             * is set. Log it and skip rather than failing, since a
             * missing report is not worth crashing anything over.
             */
            log.warn(
                    "Scheduled admin report skipped: no recipient "
                            + "configured (workbridge.admin-report.recipient-emails)."
            );
            return;
        }

        log.info(
                "Generating scheduled admin report for {} recipient(s).",
                recipients.length
        );

        try {

            Map<String, byte[]> attachments = buildReportAttachments();

            String subject =
                    "WorkBridge Business Report - "
                            + java.time.LocalDate.now().format(
                                    DateTimeFormatter.ofPattern("dd MMM yyyy")
                            );

            String body =
                    "Attached is the automated WorkBridge business report: "
                            + "revenue, workers, users, requests, payments, "
                            + "ratings, and service activity.\n\n"
                            + "This report is generated automatically on a "
                            + "schedule — no action is needed unless something "
                            + "in the numbers looks off.";

            for (String recipient : recipients) {

                boolean sent = emailService.sendEmailWithAttachments(
                        recipient,
                        subject,
                        body,
                        attachments
                );

                if (sent) {
                    log.info("Admin report sent to {}.", recipient);
                } else {
                    log.error("Admin report FAILED to send to {}.", recipient);
                }
            }

        } catch (Exception exception) {

            /*
             * A report failure should never take down the scheduler
             * itself — it just tries again next cycle.
             */
            log.error("Unexpected error while generating the scheduled admin report.", exception);
        }
    }


    private Map<String, byte[]> buildReportAttachments() {

        Map<String, byte[]> attachments = new LinkedHashMap<>();

        attachments.put("revenue-report.csv", toBytes(adminReportService.generateRevenueReport()));
        attachments.put("worker-report.csv", toBytes(adminReportService.generateWorkerReport()));
        attachments.put("user-report.csv", toBytes(adminReportService.generateUserReport()));
        attachments.put("request-report.csv", toBytes(adminReportService.generateRequestReport()));
        attachments.put("payment-report.csv", toBytes(adminReportService.generatePaymentReport()));
        attachments.put("rating-report.csv", toBytes(adminReportService.generateRatingReport()));
        attachments.put("service-report.csv", toBytes(adminReportService.generateServiceReport()));

        return attachments;
    }


    private byte[] toBytes(String csvContent) {
        return csvContent == null
                ? new byte[0]
                : csvContent.getBytes(StandardCharsets.UTF_8);
    }


    private String[] parseRecipients(String raw) {

        if (raw == null || raw.isBlank()) {
            return new String[0];
        }

        // "a@x.com, b@x.com" (space after the comma) is a common way
        // to set this env var by hand — trim so a stray leading space
        // never ends up as part of the address JavaMail sends to.
        return java.util.Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(email -> !email.isEmpty())
                .toArray(String[]::new);
    }

}
