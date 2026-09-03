package net.workBridge.WorkBridge.security;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class OtpRateLimitService {

    private static final String OTP_SEND_PREFIX =
            "workbridge:security:otp-send:";

    /*
     * Stops a worker (or a script) from spamming OTP sends — SMS
     * costs money per send, and a customer's phone doesn't need a
     * new code every few seconds. 60s is enough of a gap to block
     * spam while still feeling instant to someone who genuinely
     * didn't receive the first one.
     */
    private static final Duration RESEND_INTERVAL =
            Duration.ofSeconds(60);


    private final StringRedisTemplate redisTemplate;


    public OtpRateLimitService(
            StringRedisTemplate redisTemplate
    ) {
        this.redisTemplate =
                redisTemplate;
    }


    // ====================================================
    // CHECK / RESERVE OTP SEND
    // ====================================================

    public boolean tryReserve(
            String workerUserName,
            String requestId
    ) {

        if (workerUserName == null ||
                workerUserName.isBlank() ||
                requestId == null ||
                requestId.isBlank()) {

            return false;
        }


        String key =
                buildKey(
                        workerUserName,
                        requestId
                );


        Boolean created =
                redisTemplate
                        .opsForValue()
                        .setIfAbsent(
                                key,
                                "1",
                                RESEND_INTERVAL
                        );


        return Boolean.TRUE.equals(
                created
        );
    }


    // ====================================================
    // RELEASE RESERVATION
    // ====================================================

    public void release(
            String workerUserName,
            String requestId
    ) {

        if (workerUserName == null ||
                workerUserName.isBlank() ||
                requestId == null ||
                requestId.isBlank()) {

            return;
        }


        redisTemplate.delete(
                buildKey(
                        workerUserName,
                        requestId
                )
        );
    }


    // ====================================================
    // REMAINING SECONDS
    // ====================================================

    public long getRemainingSeconds(
            String workerUserName,
            String requestId
    ) {

        if (workerUserName == null ||
                workerUserName.isBlank() ||
                requestId == null ||
                requestId.isBlank()) {

            return 0;
        }


        Long remaining =
                redisTemplate.getExpire(
                        buildKey(
                                workerUserName,
                                requestId
                        ),
                        java.util.concurrent.TimeUnit.SECONDS
                );


        if (remaining == null ||
                remaining < 0) {

            return 0;
        }


        return remaining;
    }


    // ====================================================
    // BUILD KEY
    // ====================================================

    private String buildKey(
            String workerUserName,
            String requestId
    ) {

        return OTP_SEND_PREFIX +
                workerUserName
                        .trim()
                        .toLowerCase() +
                ":" +
                requestId.trim();
    }
}
