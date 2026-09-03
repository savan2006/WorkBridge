package net.workBridge.WorkBridge.service.notification.sms;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/*
 * Holds the Twilio credentials needed to send SMS.
 *
 * All three values come from environment variables (see
 * application.yml) so nothing sensitive is ever committed
 * to the repository.
 */
@Component
public class SmsProperties {

    @Value("${workbridge.sms.account-sid}")
    private String accountSid;

    @Value("${workbridge.sms.auth-token}")
    private String authToken;

    @Value("${workbridge.sms.from-number}")
    private String fromNumber;

    @Value("${workbridge.sms.enabled:false}")
    private boolean enabled;


    public String getAccountSid() {
        return accountSid;
    }


    public String getAuthToken() {
        return authToken;
    }


    public String getFromNumber() {
        return fromNumber;
    }


    /*
     * Lets the app run before Twilio is configured. When this is
     * false, SmsService logs the message instead of sending it,
     * so nothing breaks just because SMS isn't set up yet.
     */
    public boolean isEnabled() {
        return enabled;
    }
}
