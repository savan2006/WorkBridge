package net.workBridge.WorkBridge.controller.auth;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.dto.auth.AuthResponse;
import net.workBridge.WorkBridge.dto.auth.UserSignupRequest;
import net.workBridge.WorkBridge.dto.auth.WorkerSignupRequest;
import net.workBridge.WorkBridge.service.auth.AuthService;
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
import org.springframework.web.bind.annotation.*;

/*
 * Only signup lives here now. Login/refresh/logout/change-password
 * are all JWT-based and live in ApiAuthController under
 * /api/v1/auth/** — the app has a single, stateless authentication
 * mechanism (no HTTP session, no cookie), so there is no separate
 * "browser session login" endpoint anymore.
 */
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
    private AuditLogService auditLogService;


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
}
