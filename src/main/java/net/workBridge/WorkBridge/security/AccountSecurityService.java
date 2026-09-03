package net.workBridge.WorkBridge.security;

import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;

@Service
public class AccountSecurityService {

    private final FindByIndexNameSessionRepository<? extends Session>
            sessionRepository;

    private final JwtService jwtService;

    private final RefreshTokenService refreshTokenService;


    public AccountSecurityService(
            FindByIndexNameSessionRepository<? extends Session>
                    sessionRepository,
            JwtService jwtService,
            RefreshTokenService refreshTokenService
    ) {
        this.sessionRepository =
                sessionRepository;

        this.jwtService =
                jwtService;

        this.refreshTokenService =
                refreshTokenService;
    }


    // ====================================================
    // INVALIDATE ACCOUNT
    // ====================================================

    public void invalidateAccount(
            String userName
    ) {

        if (userName == null ||
                userName.isBlank()) {

            return;
        }


        String cleanUsername =
                userName.trim();


        // ------------------------------------------------
        // Browser session
        // ------------------------------------------------

        invalidateBrowserSessions(
                cleanUsername
        );


        // ------------------------------------------------
        // Refresh tokens
        // ------------------------------------------------

        refreshTokenService
                .revokeAllForUser(
                        cleanUsername
                );


        // ------------------------------------------------
        // Access tokens
        // ------------------------------------------------

        jwtService
                .revokeAccessTokensBefore(
                        cleanUsername,
                        Instant.now()
                );
    }


    // ====================================================
    // INVALIDATE BROWSER SESSIONS
    // ====================================================

    private void invalidateBrowserSessions(
            String userName
    ) {

        Map<String, ? extends Session> sessions =
                sessionRepository
                        .findByPrincipalName(
                                userName
                        );


        if (sessions == null ||
                sessions.isEmpty()) {

            return;
        }


        for (String sessionId :
                sessions.keySet()) {

            if (sessionId == null ||
                    sessionId.isBlank()) {

                continue;
            }


            try {

                sessionRepository.deleteById(
                        sessionId
                );

            } catch (Exception ignored) {

                /*
                 * One stale session should not prevent other
                 * sessions from being invalidated.
                 */
            }
        }
    }
}
