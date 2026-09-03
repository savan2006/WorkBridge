package net.workBridge.WorkBridge.service.auth;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.entity.auth.LoginAttempt;
import net.workBridge.WorkBridge.repository.auth.LoginAttemptRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
@Slf4j
public class LoginSecurityService {

    /*
     * 5 tries before a lockout: enough that a genuine typo or two
     * doesn't lock someone out of their own account, low enough
     * that a password-guessing script doesn't get many attempts.
     */
    private static final int MAX_FAILED_ATTEMPTS = 5;

    /*
     * 15 minutes is long enough to make repeated automated guessing
     * pointless, short enough that a real user who got locked out
     * isn't stuck waiting on support to get back in.
     */
    private static final int LOCK_MINUTES = 15;

    private final LoginAttemptRepository loginAttemptRepository;
    private final MongoTemplate mongoTemplate;

    public LoginSecurityService(
            LoginAttemptRepository loginAttemptRepository,
            MongoTemplate mongoTemplate
    ) {
        this.loginAttemptRepository = loginAttemptRepository;
        this.mongoTemplate = mongoTemplate;
    }


    // ====================================================
    // CHECK LOGIN
    // ====================================================

    public boolean isLoginBlocked(String userName, String ipAddress) {

        if (userName == null || userName.isBlank()
                || ipAddress == null || ipAddress.isBlank()) {
            return false;
        }

        LoginAttempt attempt = loginAttemptRepository
                .findByUserNameAndIpAddress(userName, ipAddress)
                .orElse(null);

        if (attempt == null) {
            return false;
        }

        LocalDateTime lockedUntil = attempt.getLockedUntil();

        if (lockedUntil == null) {
            return false;
        }

        LocalDateTime now = LocalDateTime.now();

        if (lockedUntil.isAfter(now)) {
            return true;
        }

        // ------------------------------------------------
        // Lock expired
        // ------------------------------------------------

        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("_id").is(attempt.getId()),
                        Criteria.where("lockedUntil").lte(now)
                )
        );

        Update update = new Update()
                .set("failedAttempts", 0)
                .unset("lockedUntil")
                .unset("lastFailedAt");

        mongoTemplate.updateFirst(query, update, LoginAttempt.class);

        return false;
    }


    // ====================================================
    // RECORD FAILED LOGIN
    // ====================================================

    public void recordFailedLogin(String userName, String ipAddress) {

        if (userName == null || userName.isBlank()
                || ipAddress == null || ipAddress.isBlank()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("userName").is(userName),
                        Criteria.where("ipAddress").is(ipAddress)
                )
        );

        /*
         * Atomic MongoDB increment.
         *
         * This prevents two simultaneous failed logins from
         * reading the same counter and overwriting each other.
         */
        Update update = new Update()
                .setOnInsert("userName", userName)
                .setOnInsert("ipAddress", ipAddress)
                .inc("failedAttempts", 1)
                .set("lastFailedAt", now);

        LoginAttempt updatedAttempt;

        try {

            updatedAttempt = mongoTemplate.findAndModify(
                    query,
                    update,
                    FindAndModifyOptions.options().upsert(true).returnNew(true),
                    LoginAttempt.class
            );

        } catch (DuplicateKeyException exception) {

            /*
             * Another thread may have created the same unique
             * username/IP document at the same moment.
             *
             * Retry without upsert.
             */
            updatedAttempt = mongoTemplate.findAndModify(
                    query,
                    update,
                    FindAndModifyOptions.options().returnNew(true),
                    LoginAttempt.class
            );
        }

        if (updatedAttempt == null) {
            return;
        }

        int failedAttempts = updatedAttempt.getFailedAttempts() == null
                ? 0
                : updatedAttempt.getFailedAttempts();

        // ------------------------------------------------
        // Apply lock after threshold
        // ------------------------------------------------

        if (failedAttempts >= MAX_FAILED_ATTEMPTS) {

            log.warn(
                    "Account locked after {} failed login attempts: userName={}, ipAddress={}",
                    failedAttempts,
                    userName,
                    ipAddress
            );

            LocalDateTime lockedUntil = now.plusMinutes(LOCK_MINUTES);

            Query lockQuery = new Query(
                    new Criteria().andOperator(
                            Criteria.where("_id").is(updatedAttempt.getId()),
                            Criteria.where("failedAttempts").gte(MAX_FAILED_ATTEMPTS)
                    )
            );

            Update lockUpdate = new Update().set("lockedUntil", lockedUntil);

            mongoTemplate.updateFirst(lockQuery, lockUpdate, LoginAttempt.class);
        }
    }


    // ====================================================
    // SUCCESSFUL LOGIN
    // ====================================================

    public void clearFailedAttempts(String userName, String ipAddress) {

        if (userName == null || userName.isBlank()
                || ipAddress == null || ipAddress.isBlank()) {
            return;
        }

        Query query = new Query(
                new Criteria().andOperator(
                        Criteria.where("userName").is(userName),
                        Criteria.where("ipAddress").is(ipAddress)
                )
        );

        Update update = new Update()
                .set("failedAttempts", 0)
                .unset("lockedUntil")
                .unset("lastFailedAt");

        mongoTemplate.updateFirst(query, update, LoginAttempt.class);
    }


    // ====================================================
    // REMAINING LOCK TIME
    // ====================================================

    public long getRemainingLockMinutes(String userName, String ipAddress) {

        LoginAttempt attempt = loginAttemptRepository
                .findByUserNameAndIpAddress(userName, ipAddress)
                .orElse(null);

        if (attempt == null || attempt.getLockedUntil() == null) {
            return 0;
        }

        LocalDateTime now = LocalDateTime.now();

        if (!attempt.getLockedUntil().isAfter(now)) {
            return 0;
        }

        long minutes = Duration.between(now, attempt.getLockedUntil()).toMinutes();

        return Math.max(1, minutes);
    }
}
