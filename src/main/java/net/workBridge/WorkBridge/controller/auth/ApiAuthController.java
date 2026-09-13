package net.workBridge.WorkBridge.controller.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.dto.auth.ChangePasswordRequest;
import net.workBridge.WorkBridge.dto.auth.JwtTokenResponse;
import net.workBridge.WorkBridge.dto.auth.LoginRequest;
import net.workBridge.WorkBridge.dto.auth.RefreshTokenRequest;
import net.workBridge.WorkBridge.security.JwtService;
import net.workBridge.WorkBridge.security.RefreshTokenService;
import net.workBridge.WorkBridge.service.auth.LoginSecurityService;
import net.workBridge.WorkBridge.service.admin.AuditLogService;
import net.workBridge.WorkBridge.service.user.UserService;
import net.workBridge.WorkBridge.service.worker.WorkerService;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.entity.worker.Worker;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping("/api/v1/auth")
@Slf4j
public class ApiAuthController {

    private final AuthenticationManager authenticationManager;

    private final JwtService jwtService;

    private final RefreshTokenService refreshTokenService;

    private final LoginSecurityService loginSecurityService;

    private final AuditLogService auditLogService;

    private final UserService userService;

    private final WorkerService workerService;

    private final PasswordEncoder passwordEncoder;

    private final UserDetailsService userDetailsService;


    public ApiAuthController(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            LoginSecurityService loginSecurityService,
            AuditLogService auditLogService,
            UserService userService,
            WorkerService workerService,
            PasswordEncoder passwordEncoder,
            UserDetailsService userDetailsService
    ) {
        this.authenticationManager =
                authenticationManager;

        this.jwtService =
                jwtService;

        this.refreshTokenService =
                refreshTokenService;

        this.loginSecurityService =
                loginSecurityService;

        this.auditLogService =
                auditLogService;

        this.userService =
                userService;

        this.workerService =
                workerService;

        this.passwordEncoder =
                passwordEncoder;

        this.userDetailsService =
                userDetailsService;
    }


    // ====================================================
    // API LOGIN
    // ====================================================

    @PostMapping("/login")
    public ResponseEntity<JwtTokenResponse> login(
            @Valid @RequestBody(required = false) LoginRequest request,
            HttpServletRequest httpRequest
    ) {

        if (request == null ||
                request.getUserName() == null ||
                request.getPassword() == null ||
                request.getUserName().isBlank() ||
                request.getPassword().isBlank()) {

            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(
                            errorResponse(
                                    400,
                                    "Username and password are required"
                            )
                    );
        }

        String userName =
                request.getUserName()
                        .trim();


        String ipAddress =
                httpRequest.getRemoteAddr();


        // ------------------------------------------------
        // LOGIN RATE LIMIT
        // ------------------------------------------------

        if (loginSecurityService.isLoginBlocked(
                userName,
                ipAddress
        )) {

            long remainingMinutes =
                    loginSecurityService
                            .getRemainingLockMinutes(
                                    userName,
                                    ipAddress
                            );


            return ResponseEntity
                    .status(
                            HttpStatus.TOO_MANY_REQUESTS
                    )
                    .body(
                            errorResponse(
                                    429,
                                    "Too many failed login attempts. Try again in "
                                            + remainingMinutes
                                            + " minute(s)."
                            )
                    );
        }


        try {

            Authentication authentication =
                    authenticationManager.authenticate(
                            new UsernamePasswordAuthenticationToken(
                                    userName,
                                    request.getPassword()
                            )
                    );


            // ------------------------------------------------
            // LOGIN SUCCESS
            // ------------------------------------------------

            loginSecurityService
                    .clearFailedAttempts(
                            userName,
                            ipAddress
                    );


            auditLogService.log(
                    "LOGIN_SUCCESS",
                    "USER",
                    userName,
                    "Successful login (JWT API) from IP " + ipAddress + "."
            );


            String role =
                    authentication
                            .getAuthorities()
                            .stream()
                            .findFirst()
                            .map(
                                    authority ->
                                            authority.getAuthority()
                            )
                            .orElse(null);


            if (role == null ||
                    role.isBlank()) {

                return ResponseEntity
                        .status(
                                HttpStatus.UNAUTHORIZED
                        )
                        .body(
                                errorResponse(
                                        401,
                                        "Authentication failed."
                                )
                        );
            }


            String normalizedRole =
                    normalizeRole(
                            role
                    );


            String accessToken =
                    jwtService.createAccessToken(
                            authentication.getName(),
                            normalizedRole
                    );


            String refreshToken =
                    jwtService.createRefreshToken();


            refreshTokenService.save(
                    refreshToken,
                    authentication.getName(),
                    normalizedRole
            );


            /*
             * Existing project behavior updates last-login only
             * for USER accounts.
             */
            if ("USER".equals(
                    normalizedRole
            )) {

                userService.updateLastLogin(
                        authentication.getName()
                );
            }


            return ResponseEntity.ok(
                    createTokenResponse(
                            accessToken,
                            refreshToken,
                            authentication.getName(),
                            normalizedRole,
                            "Login successful"
                    )
            );


        } catch (AuthenticationException exception) {

            loginSecurityService
                    .recordFailedLogin(
                            userName,
                            ipAddress
                    );


            auditLogService.log(
                    "LOGIN_FAILURE",
                    "USER",
                    userName,
                    "Failed login attempt (JWT API) from IP " + ipAddress + "."
            );


            return ResponseEntity
                    .status(
                            HttpStatus.UNAUTHORIZED
                    )
                    .body(
                            errorResponse(
                                    401,
                                    "Invalid username or password"
                            )
                    );
        }
    }


    // ====================================================
    // REFRESH TOKEN
    // ====================================================

    @PostMapping("/refresh")
    public ResponseEntity<JwtTokenResponse> refresh(
            @Valid @RequestBody RefreshTokenRequest request
    ) {

        RefreshTokenService.RefreshTokenData tokenData =
                refreshTokenService.consume(
                        request.getRefreshToken()
                );


        // ------------------------------------------------
        // Invalid / expired token
        // ------------------------------------------------

        if (tokenData == null) {

            return ResponseEntity
                    .status(
                            HttpStatus.UNAUTHORIZED
                    )
                    .body(
                            errorResponse(
                                    401,
                                    "Invalid or expired refresh token."
                            )
                    );
        }


        // ------------------------------------------------
        // Refresh-token replay
        // ------------------------------------------------

        if (tokenData.replayDetected()) {

            log.warn(
                    "Refresh token reuse detected for user={} — "
                            + "revoking all sessions.",
                    tokenData.userName()
            );

            auditLogService.log(
                    "REFRESH_TOKEN_REUSE_DETECTED",
                    "USER",
                    tokenData.userName(),
                    "A previously-used refresh token was presented "
                            + "again. All sessions for this account "
                            + "have been revoked as a precaution."
            );

            refreshTokenService.revokeAllForUser(
                    tokenData.userName()
            );


            return ResponseEntity
                    .status(
                            HttpStatus.UNAUTHORIZED
                    )
                    .body(
                            errorResponse(
                                    401,
                                    "Refresh token reuse detected."
                            )
                    );
        }


        // ------------------------------------------------
        // Load CURRENT account state
        // ------------------------------------------------

        UserDetails userDetails;

        try {

            userDetails =
                    userDetailsService
                            .loadUserByUsername(
                                    tokenData.userName()
                            );

        } catch (Exception exception) {

            /*
             * Account no longer exists or cannot be loaded.
             *
             * The remaining refresh-token family is revoked.
             */
            refreshTokenService
                    .revokeAllForUser(
                            tokenData.userName()
                    );


            return ResponseEntity
                    .status(
                            HttpStatus.UNAUTHORIZED
                    )
                    .body(
                            errorResponse(
                                    401,
                                    "Account is not available."
                            )
                    );
        }


        // ------------------------------------------------
        // Account disabled
        // ------------------------------------------------

        if (!userDetails.isEnabled()) {

            refreshTokenService
                    .revokeAllForUser(
                            tokenData.userName()
                    );


            return ResponseEntity
                    .status(
                            HttpStatus.UNAUTHORIZED
                    )
                    .body(
                            errorResponse(
                                    401,
                                    "Account is not available."
                            )
                    );
        }


        // ------------------------------------------------
        // Verify current role
        // ------------------------------------------------

        String currentRole =
                userDetails
                        .getAuthorities()
                        .stream()
                        .findFirst()
                        .map(
                                authority ->
                                        authority.getAuthority()
                        )
                        .orElse(null);


        if (currentRole == null ||
                currentRole.isBlank()) {

            refreshTokenService
                    .revokeAllForUser(
                            tokenData.userName()
                    );


            return ResponseEntity
                    .status(
                            HttpStatus.UNAUTHORIZED
                    )
                    .body(
                            errorResponse(
                                    401,
                                    "Account is not available."
                            )
                    );
        }


        String normalizedCurrentRole =
                normalizeRole(
                        currentRole
                );


        /*
         * Do not trust a stale role stored in Redis.
         *
         * The current role from Mongo-backed UserDetailsService
         * is authoritative.
         */
        String newAccessToken =
                jwtService.createAccessToken(
                        userDetails.getUsername(),
                        normalizedCurrentRole
                );


        String newRefreshToken =
                jwtService.createRefreshToken();


        refreshTokenService.saveRotatedToken(
                newRefreshToken,
                userDetails.getUsername(),
                normalizedCurrentRole,
                tokenData.familyId()
        );


        return ResponseEntity.ok(
                createTokenResponse(
                        newAccessToken,
                        newRefreshToken,
                        userDetails.getUsername(),
                        normalizedCurrentRole,
                        "Token refreshed successfully"
                )
        );
    }


    // ====================================================
    // CHANGE PASSWORD
    // ====================================================

    /*
     * For a user who is already logged in and knows their current
     * password — different from the forgot-password flow, which is
     * for someone who's locked out. Requires the current password
     * to be re-entered even though the caller is authenticated, so
     * a hijacked but still-valid session can't be used to lock the
     * real owner out permanently. Revokes every refresh token for
     * the account afterward, same as a forgot-password reset, so
     * this device (and every other) needs to log in again with the
     * new password — that's the confirmation the change worked.
     */
    @PostMapping("/change-password")
    public ResponseEntity<JwtTokenResponse> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            Authentication authentication
    ) {

        String userName = authentication.getName();

        User user = userService.findByUsername(userName);
        Worker worker = null;

        if (user == null) {
            worker = workerService.findByUsername(userName);
        }

        if (user == null && worker == null) {

            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(
                            new JwtTokenResponse(
                                    false, 404, "Account not found.",
                                    null, null, null, 0, null, null
                            )
                    );
        }

        String currentEncodedPassword =
                user != null
                        ? user.getPassword()
                        : worker.getPassword();

        if (!passwordEncoder.matches(
                request.getCurrentPassword(),
                currentEncodedPassword
        )) {

            log.warn(
                    "Change-password rejected: wrong current password for userName={}",
                    userName
            );

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(
                            new JwtTokenResponse(
                                    false, 401, "Current password is incorrect.",
                                    null, null, null, 0, null, null
                            )
                    );
        }

        String newEncodedPassword =
                passwordEncoder.encode(request.getNewPassword());

        String accountType;

        if (user != null) {

            user.setPassword(newEncodedPassword);
            userService.saveUser(user);
            accountType = "USER";

        } else {

            worker.setPassword(newEncodedPassword);
            workerService.saveWorker(worker);
            accountType = "WORKER";
        }

        refreshTokenService.revokeAllForUser(userName);

        auditLogService.log(
                "PASSWORD_CHANGED",
                accountType,
                userName,
                "Password changed by the account owner; all sessions revoked."
        );

        log.info("Password changed for userName={}", userName);

        return ResponseEntity.ok(
                new JwtTokenResponse(
                        true, 200,
                        "Password changed. Please log in again.",
                        null, null, null, 0, null, null
                )
        );
    }


    // ====================================================
    // LOGOUT
    // ====================================================

    @PostMapping("/logout")
    public ResponseEntity<JwtTokenResponse> logout(
            @Valid @RequestBody RefreshTokenRequest request,
            @RequestHeader(
                    value = "Authorization",
                    required = false
            ) String authorization
    ) {

        // ------------------------------------------------
        // Revoke access token
        // ------------------------------------------------

        if (authorization != null &&
                authorization.startsWith(
                        "Bearer "
                )) {

            String accessToken =
                    authorization
                            .substring(7)
                            .trim();


            if (!accessToken.isBlank()) {

                try {

                    jwtService.revokeAccessToken(
                            accessToken
                    );

                } catch (Exception ignored) {

                    /*
                     * Access token may already be expired or invalid.
                     * The refresh token must still be revoked.
                     */
                }
            }
        }


        // ------------------------------------------------
        // Revoke refresh token
        // ------------------------------------------------

        refreshTokenService.revoke(
                request.getRefreshToken()
        );


        SecurityContextHolder.clearContext();


        return ResponseEntity.ok(
                new JwtTokenResponse(
                        true,
                        200,
                        "Logout successful",
                        null,
                        null,
                        null,
                        0,
                        null,
                        null
                )
        );
    }


    // ====================================================
    // TOKEN RESPONSE
    // ====================================================

    private JwtTokenResponse createTokenResponse(
            String accessToken,
            String refreshToken,
            String userName,
            String role,
            String message
    ) {

        long expiresIn =
                jwtService
                        .getAccessTokenLifetime()
                        .getSeconds();


        return new JwtTokenResponse(
                true,
                200,
                message,
                "Bearer",
                accessToken,
                refreshToken,
                expiresIn,
                userName,
                role
        );
    }


    // ====================================================
    // ERROR RESPONSE
    // ====================================================

    private JwtTokenResponse errorResponse(
            int status,
            String message
    ) {

        return new JwtTokenResponse(
                false,
                status,
                message,
                null,
                null,
                null,
                0,
                null,
                null
        );
    }


    // ====================================================
    // NORMALIZE ROLE
    // ====================================================

    private String normalizeRole(
            String role
    ) {

        if (role.startsWith("ROLE_")) {

            return role.substring(
                    5
            );
        }


        return role;
    }
}
