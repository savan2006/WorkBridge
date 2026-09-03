package net.workBridge.WorkBridge.service.notification.sms;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import net.workBridge.WorkBridge.service.notification.mail.EmailService;

/*
 * Sends short text messages through Twilio.
 *
 * We call Twilio's plain REST API with RestTemplate instead of
 * pulling in the Twilio SDK. One less dependency to manage, and
 * the API itself is just a single authenticated POST request.
 *
 * Used for short, time-sensitive messages (arrival OTPs, quick
 * status pings) where email is too slow or too easy to miss.
 * Longer, detailed updates should still go through EmailService.
 */
@Service
@Slf4j
public class SmsService {

    private static final String TWILIO_MESSAGES_URL =
            "https://api.twilio.com/2010-04-01/Accounts/%s/Messages.json";


    @Autowired
    private SmsProperties smsProperties;

    @Autowired
    private RestTemplate smsRestTemplate;


    /**
     * Sends a text message to the given phone number.
     *
     * Returns true if Twilio accepted the message, false otherwise.
     * This never throws — a failed SMS should not stop the calling
     * flow (e.g. arrival OTP generation) from finishing. Callers
     * that need to react to a failure (like falling back to email)
     * should check the return value.
     */
    public boolean sendSms(String toPhoneNumber, String message) {

        if (toPhoneNumber == null || toPhoneNumber.isBlank()) {
            log.warn("sendSms called with no phone number, skipping.");
            return false;
        }

        if (message == null || message.isBlank()) {
            log.warn("sendSms called with an empty message, skipping.");
            return false;
        }

        if (!smsProperties.isEnabled()) {
            /*
             * SMS is not configured yet (no Twilio credentials set).
             * We log instead of sending so local/dev environments
             * still work without a Twilio account.
             */
            log.info("SMS disabled, would have sent to {}: {}", toPhoneNumber, message);
            return false;
        }

        try {

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            headers.set("Authorization", basicAuthHeader());

            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("To", toPhoneNumber);
            body.add("From", smsProperties.getFromNumber());
            body.add("Body", message);

            HttpEntity<MultiValueMap<String, String>> request =
                    new HttpEntity<>(body, headers);

            String url = String.format(TWILIO_MESSAGES_URL, smsProperties.getAccountSid());

            var response = smsRestTemplate.postForEntity(url, request, String.class);

            HttpStatusCode status = response.getStatusCode();

            if (status.is2xxSuccessful()) {
                log.info("SMS sent to {}", maskPhoneNumber(toPhoneNumber));
                return true;
            }

            log.error("Twilio rejected SMS to {}, status {}", maskPhoneNumber(toPhoneNumber), status);
            return false;

        } catch (Exception exception) {
            /*
             * Network issues, bad credentials, invalid number, etc.
             * We swallow the exception on purpose (see method comment)
             * but log it in full so it shows up in the audit trail.
             */
            log.error("Exception while sending SMS to {}", maskPhoneNumber(toPhoneNumber), exception);
            return false;
        }
    }


    private String basicAuthHeader() {

        String credentials = smsProperties.getAccountSid() + ":" + smsProperties.getAuthToken();

        String encoded = Base64.getEncoder()
                .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));

        return "Basic " + encoded;
    }


    /*
     * Keeps full phone numbers out of the logs. Only the last
     * 4 digits are shown, e.g. "******7890".
     */
    private String maskPhoneNumber(String phoneNumber) {

        if (phoneNumber.length() <= 4) {
            return "****";
        }

        String lastFour = phoneNumber.substring(phoneNumber.length() - 4);

        return "*".repeat(phoneNumber.length() - 4) + lastFour;
    }
}
