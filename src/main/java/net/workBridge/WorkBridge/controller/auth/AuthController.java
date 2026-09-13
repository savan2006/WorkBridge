package net.workBridge.WorkBridge.controller.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.dto.auth.AuthResponse;
import net.workBridge.WorkBridge.dto.auth.LoginRequest;
import net.workBridge.WorkBridge.dto.auth.UserSignupRequest;
import net.workBridge.WorkBridge.dto.auth.WorkerSignupRequest;
import net.workBridge.WorkBridge.service.auth.AuthService;
import net.workBridge.WorkBridge.service.auth.LoginSecurityService;
import net.workBridge.WorkBridge.service.admin.AuditLogService;
import net.workBridge.WorkBridge.service.user.UserService;
import net.workBridge.WorkBridge.service.worker.WorkerService;
import net.workBridge.WorkBridge.service.user.UserNotificationDispatcher;
import net.workBridge.WorkBridge.service.worker.WorkerNotificationDispatcher;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.entity.worker.Worker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@Slf4j
public class AuthController {

    @Autowired
    private AuthService authService;


    @Autowired
    private UserService userService;


    @Autowired
    private WorkerService workerService;


    @Autowired
    private UserNotificationDispatcher userNotificationDispatcher;


    @Autowired
    private WorkerNotificationDispatcher workerNotificationDispatcher;


    @Autowired
    private LoginSecurityService loginSecurityService;


    @Autowired
    private AuditLogService auditLogService;


    @Autowired
    private AuthenticationManager authenticationManager;


    private final HttpSessionSecurityContextRepository
            securityContextRepository =
            new HttpSessionSecurityContextRepository();


    // ====================================================
    // USER SIGNUP
    // ====================================================

    @PostMapping("/signup/user")
    public ResponseEntity<AuthResponse> signupUser(
            @Valid
            @RequestBody
            UserSignupRequest request
    ) {

        authService.signupUser(
                request
        );


        auditLogService.log(
                "SIGNUP_SUCCESS",
                "USER",
                request.getUserName(),
                "New user account created."
        );


        User newUser =
                userService.findByUsername(
                        request.getUserName()
                );

        userNotificationDispatcher.notifyUserWelcome(
                newUser
        );


        return ResponseEntity
                .status(
                        HttpStatus.CREATED
                )
                .body(
                        new AuthResponse(
                                true,
                                201,
                                "User registered successfully",
                                request.getUserName(),
                                "USER"
                        )
                );
    }


    // ====================================================
    // WORKER SIGNUP
    // ====================================================

    @PostMapping("/signup/worker")
    public ResponseEntity<AuthResponse> signupWorker(
            @Valid
            @RequestBody
            WorkerSignupRequest request
    ) {

        authService.signupWorker(
                request
        );


        auditLogService.log(
                "SIGNUP_SUCCESS",
                "WORKER",
                request.getUserName(),
                "New worker account created."
        );


        Worker newWorker =
                workerService.findByUsername(
                        request.getUserName()
                );

        workerNotificationDispatcher.notifyWorkerWelcome(
                newWorker
        );


        return ResponseEntity
                .status(
                        HttpStatus.CREATED
                )
                .body(
                        new AuthResponse(
                                true,
                                201,
                                "Worker registered successfully",
                                request.getUserName(),
                                "WORKER"
                        )
                );
    }


    // ====================================================
    // LOGIN
    // ====================================================

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid
            @RequestBody(required = false)
            LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {

        if (request == null ||
                request.getUserName() == null ||
                request.getPassword() == null ||
                request.getUserName().isBlank() ||
                request.getPassword().isBlank()) {

            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(
                            new AuthResponse(
                                    false,
                                    400,
                                    "Username and password are required",
                                    null,
                                    null
                            )
                    );
        }

        String userName =
                request.getUserName()
                        .trim();


        String ipAddress =
                getClientIpAddress(
                        httpRequest
                );


        // ------------------------------------------------
        // Login rate-limit check
        // ------------------------------------------------

        if (loginSecurityService
                .isLoginBlocked(
                        userName,
                        ipAddress
                )) {

            return ResponseEntity
                    .status(
                            HttpStatus.TOO_MANY_REQUESTS
                    )
                    .body(
                            new AuthResponse(
                                    false,
                                    429,
                                    "Too many failed login attempts. Please try again later.",
                                    null,
                                    null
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
            // Successful login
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
                    "Successful login from IP " + ipAddress + "."
            );


            /*
             * A short security ping, not a detailed notification —
             * this endpoint authenticates both users and workers, so
             * check both rather than assume. The lookup itself is a
             * fast, indexed read and stays here; only the actual SMS
             * send (the part that talks to Twilio over the network)
             * moves off this thread.
             */
            String loggedInPhoneNumber = null;

            User loggedInUser =
                    userService.findByUsername(userName);

            if (loggedInUser != null) {
                loggedInPhoneNumber = loggedInUser.getPhoneNumber();
            } else {

                Worker loggedInWorker =
                        workerService.findByUsername(userName);

                if (loggedInWorker != null) {
                    loggedInPhoneNumber = loggedInWorker.getPhoneNumber();
                }
            }

            userNotificationDispatcher.notifyLogin(
                    loggedInPhoneNumber,
                    userName
            );


            SecurityContext context =
                    SecurityContextHolder
                            .createEmptyContext();


            context.setAuthentication(
                    authentication
            );


            SecurityContextHolder.setContext(
                    context
            );


            securityContextRepository.saveContext(
                    context,
                    httpRequest,
                    httpResponse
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


            if ("ROLE_USER".equals(role)) {

                userService.updateLastLogin(
                        authentication.getName()
                );
            }


            return ResponseEntity.ok(
                    new AuthResponse(
                            true,
                            200,
                            "Login successful",
                            authentication.getName(),
                            role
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
                    "Failed login attempt from IP " + ipAddress + "."
            );


            return ResponseEntity
                    .status(
                            HttpStatus.UNAUTHORIZED
                    )
                    .body(
                            new AuthResponse(
                                    false,
                                    401,
                                    "Invalid username or password",
                                    null,
                                    null
                            )
                    );
        }
    }


    // ====================================================
    // LOGOUT
    // ====================================================

    @PostMapping("/logout")
    public ResponseEntity<AuthResponse> logout(
            HttpSession session
    ) {

        SecurityContextHolder.clearContext();


        if (session != null) {

            session.invalidate();
        }


        return ResponseEntity.ok(
                new AuthResponse(
                        true,
                        200,
                        "Logout successful",
                        null,
                        null
                )
        );
    }


    // ====================================================
    // CLIENT IP
    // ====================================================

    private String getClientIpAddress(
            HttpServletRequest request
    ) {

        String remoteAddress =
                request.getRemoteAddr();


        if (remoteAddress == null ||
                remoteAddress.isBlank()) {

            return "unknown";
        }


        return remoteAddress.trim();
    }
}
