package net.workBridge.WorkBridge.service.auth;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.service.admin.AuditLogService;
import net.workBridge.WorkBridge.entity.auth.PasswordResetToken;
import net.workBridge.WorkBridge.repository.auth.PasswordResetTokenRepository;
import net.workBridge.WorkBridge.service.user.UserNotificationDispatcher;
import net.workBridge.WorkBridge.service.worker.WorkerNotificationDispatcher;
import net.workBridge.WorkBridge.security.RefreshTokenService;
import net.workBridge.WorkBridge.security.TokenHashService;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.repository.user.UserRepository;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

/*
 * Handles "forgot password" end to end: issuing a reset token by
 * email, and consuming that token to actually change the password.
 *
 * Security properties this class is responsible for maintaining:
 *   - the raw token only ever exists in the email, never in the DB
 *     (only its hash is stored, via TokenHashService)
 *   - a token is single-use and expires after a short window
 *   - requestReset() always behaves the same way whether or not the
 *     email belongs to an account, so this endpoint can't be used to
 *     find out which emails are registered
 *   - a successful reset revokes every existing refresh token for
 *     the account, so a reset triggered because of a compromised
 *     account also kicks out whoever had the old password
 */
@Service
@Slf4j
public class PasswordResetService {

    private static final int TOKEN_VALID_MINUTES = 60;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WorkerRepository workerRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TokenHashService tokenHashService;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private UserNotificationDispatcher userNotificationDispatcher;

    @Autowired
    private WorkerNotificationDispatcher workerNotificationDispatcher;

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private PasswordResetRateLimitService passwordResetRateLimitService;


    // ====================================================
    // REQUEST RESET
    // ====================================================

    /**
     * Looks up the email against both User and Worker, and if a
     * match is found, emails a reset link. Always returns normally
     * either way — the caller (controller) should show the same
     * "if that email exists, we've sent a link" message regardless,
     * so this can't be used to probe which emails are registered.
     */
    public void requestReset(String email) {

        if (email == null || email.isBlank()) {
            return;
        }

        /*
         * Checked first, before any DB lookup — and rejected the
         * exact same silent way as "no matching account" below.
         * The controller always shows the same "check your email"
         * page regardless, so a rate-limited request must behave
         * identically to every other outcome here, or the response
         * itself becomes a way to learn whether an email is
         * registered (rate-limited implies it was found before).
         */
        if (!passwordResetRateLimitService.tryReserve(email)) {

            log.info("Password reset request rate-limited.");
            return;
        }

        User user = userRepository.findByEmail(email);

        if (user != null) {
            issueToken(user.getUserName(), "USER", email);
            return;
        }

        Worker worker = workerRepository.findByEmail(email);

        if (worker != null) {
            issueToken(worker.getUserName(), "WORKER", email);
            return;
        }

        // No match. Deliberately not logging the email itself here —
        // logging every guessed email from an automated scan would
        // fill the logs with noise without adding real signal.
        log.info("Password reset requested for an email with no matching account.");
    }


    private void issueToken(String userName, String accountType, String email) {

        // At most one live reset token per account at a time — keeps
        // the mental model simple and means an old, forgotten link
        // can't be used once a newer one has been requested.
        passwordResetTokenRepository.deleteByUserName(userName);

        String rawToken = UUID.randomUUID().toString();

        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUserName(userName);
        resetToken.setAccountType(accountType);
        resetToken.setTokenHash(tokenHashService.hash(rawToken));
        resetToken.setExpiresAt(LocalDateTime.now().plusMinutes(TOKEN_VALID_MINUTES));
        resetToken.setUsed(false);
        resetToken.setCreatedAt(LocalDateTime.now());

        passwordResetTokenRepository.save(resetToken);

        if ("USER".equals(accountType)) {
            userNotificationDispatcher.notifyUserPasswordReset(email, userName, rawToken);
        } else {
            workerNotificationDispatcher.notifyWorkerPasswordReset(email, userName, rawToken);
        }

        auditLogService.log(
                "PASSWORD_RESET_REQUESTED",
                accountType,
                userName,
                "Password reset link issued."
        );

        log.info("Password reset link issued for userName={}", userName);
    }


    // ====================================================
    // RESET PASSWORD
    // ====================================================

    /**
     * Consumes a reset token and sets the new password. Returns
     * true on success, false if the token is missing, expired, or
     * already used — the controller turns that into a generic
     * "this link is invalid or has expired" message rather than
     * distinguishing the reasons, so an attacker probing tokens
     * doesn't get more information than a legitimate user would.
     */
    public boolean resetPassword(String rawToken, String newPassword) {

        if (rawToken == null || rawToken.isBlank()) {
            return false;
        }

        String tokenHash = tokenHashService.hash(rawToken);

        PasswordResetToken resetToken =
                passwordResetTokenRepository.findByTokenHash(tokenHash);

        if (resetToken == null) {
            return false;
        }

        if (resetToken.isUsed()) {

            log.warn(
                    "Reuse attempt on an already-used password reset "
                            + "token for userName={}",
                    resetToken.getUserName()
            );

            return false;
        }

        if (resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            return false;
        }

        boolean applied = applyNewPassword(
                resetToken.getUserName(),
                resetToken.getAccountType(),
                newPassword
        );

        if (!applied) {
            return false;
        }

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);

        // A password reset should invalidate any session started
        // with the old password — including an attacker's, if that's
        // why the user is resetting it in the first place.
        refreshTokenService.revokeAllForUser(resetToken.getUserName());

        auditLogService.log(
                "PASSWORD_RESET_COMPLETED",
                resetToken.getAccountType(),
                resetToken.getUserName(),
                "Password was reset and all sessions were revoked."
        );

        log.info(
                "Password reset completed for userName={}",
                resetToken.getUserName()
        );

        return true;
    }


    private boolean applyNewPassword(
            String userName,
            String accountType,
            String newPassword
    ) {

        String encoded = passwordEncoder.encode(newPassword);

        if ("USER".equals(accountType)) {

            User user = userRepository.findByUserName(userName);

            if (user == null) {
                return false;
            }

            user.setPassword(encoded);
            userRepository.save(user);
            return true;
        }

        if ("WORKER".equals(accountType)) {

            Worker worker = workerRepository.findByUserName(userName);

            if (worker == null) {
                return false;
            }

            worker.setPassword(encoded);
            workerRepository.save(worker);
            return true;
        }

        return false;
    }
}
