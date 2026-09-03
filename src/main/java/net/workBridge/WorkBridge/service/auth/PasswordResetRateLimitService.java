package net.workBridge.WorkBridge.service.auth;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Locale;

/*
 * Stops the forgot-password endpoint from being spammed against
 * one email address — without this, anyone could hit it in a loop
 * and flood a target's inbox/phone with reset links, or run up the
 * SMS/email bill doing it. Same setIfAbsent + TTL pattern as
 * OtpRateLimitService, just keyed by email instead of
 * worker+request, since a caller here isn't authenticated yet and
 * email is the only identifier available at this point.
 */
@Service
public class PasswordResetRateLimitService {

    private static final String RESET_REQUEST_PREFIX =
            "workbridge:security:password-reset:";

    private static final Duration RESET_REQUEST_INTERVAL =
            Duration.ofMinutes(2);

    private final StringRedisTemplate redisTemplate;


    public PasswordResetRateLimitService(
            StringRedisTemplate redisTemplate
    ) {
        this.redisTemplate = redisTemplate;
    }


    /**
     * Returns true if a reset request for this email is currently
     * allowed (and reserves the slot), false if one was already
     * requested within the last {@link #RESET_REQUEST_INTERVAL}.
     */
    public boolean tryReserve(String email) {

        if (email == null || email.isBlank()) {
            return false;
        }

        Boolean created =
                redisTemplate
                        .opsForValue()
                        .setIfAbsent(
                                buildKey(email),
                                "1",
                                RESET_REQUEST_INTERVAL
                        );

        return Boolean.TRUE.equals(created);
    }


    private String buildKey(String email) {

        return RESET_REQUEST_PREFIX
                + email.trim().toLowerCase(Locale.ROOT);
    }
}
