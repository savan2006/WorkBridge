package net.workBridge.WorkBridge.security;

import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class AccountSecurityService {

    private final JwtService jwtService;

    private final RefreshTokenService refreshTokenService;


    public AccountSecurityService(
            JwtService jwtService,
            RefreshTokenService refreshTokenService
    ) {
        this.jwtService =
                jwtService;

        this.refreshTokenService =
                refreshTokenService;
    }


    // ====================================================
    // INVALIDATE ACCOUNT
    // ====================================================

    /**
     * Invalidates all authentication credentials issued to an account.
     *
     * The application uses stateless JWT authentication, so there is no
     * server-side browser session to remove. Refresh tokens are revoked
     * and an account-wide access-token revocation marker is stored in Redis.
     */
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
}
