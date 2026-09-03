package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminSystemRiskResponse;
import net.workBridge.WorkBridge.entity.auth.LoginAttempt;
import net.workBridge.WorkBridge.repository.auth.LoginAttemptRepository;
import net.workBridge.WorkBridge.entity.admin.AuditLog;
import net.workBridge.WorkBridge.repository.admin.AuditLogRepository;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import net.workBridge.WorkBridge.entity.admin.Admin;

@Service
public class AdminSystemRiskAnalyticsService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;

    @Autowired
    private LoginAttemptRepository loginAttemptRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;


    // ----------------------------------------------------
    // System Risk Analytics
    // ----------------------------------------------------

    public AdminSystemRiskResponse getSystemRiskAnalytics() {

        AdminSystemRiskResponse response =
                new AdminSystemRiskResponse();


        // ------------------------------------------------
        // Failed OTP Attempts
        // ------------------------------------------------

        long failedOtpAttempts =
                getFailedOtpAttempts();


        // ------------------------------------------------
        // Failed Login Attempts
        // ------------------------------------------------

        long failedLoginAttempts =
                getFailedLoginAttempts();


        // ------------------------------------------------
        // Admin Activity Logs
        // ------------------------------------------------

        long adminActivityLogs =
                getAdminActivityLogCount();


        // ------------------------------------------------
        // Response
        // ------------------------------------------------

        response.setFailedOtpAttempts(
                failedOtpAttempts
        );

        response.setFailedLoginAttempts(
                failedLoginAttempts
        );

        response.setAdminActivityLogs(
                adminActivityLogs
        );


        return response;

    }


    // ----------------------------------------------------
    // Failed OTP Attempts
    // ----------------------------------------------------

    private long getFailedOtpAttempts() {

        List<ServiceRequest> requests =
                serviceRequestRepository.findAll();


        long failedAttempts = 0;


        for (ServiceRequest request : requests) {

            if (request.getOtpAttempts() == null) {
                continue;
            }


            /*
             * otpAttempts represents unsuccessful OTP
             * verification attempts in your current model.
             */

            if (request.getOtpAttempts() > 0) {

                failedAttempts +=
                        request.getOtpAttempts();

            }

        }


        return failedAttempts;

    }


    // ----------------------------------------------------
    // Failed Login Attempts
    // ----------------------------------------------------

    private long getFailedLoginAttempts() {

        List<LoginAttempt> attempts =
                loginAttemptRepository.findAll();


        long totalFailedAttempts = 0;


        for (LoginAttempt attempt : attempts) {

            if (attempt.getFailedAttempts() == null) {
                continue;
            }

            totalFailedAttempts +=
                    attempt.getFailedAttempts();
        }


        return totalFailedAttempts;

    }


    // ----------------------------------------------------
    // Admin Activity Logs
    // ----------------------------------------------------

    private long getAdminActivityLogCount() {

        List<AuditLog> logs =
                auditLogRepository.findAll();


        long adminActionCount = 0;


        for (AuditLog auditLogEntry : logs) {

            /*
             * Only actions actually performed by an admin —
             * not every audit entry (signups, payments, etc.
             * are audited too, but are not "admin activity").
             */

            if (auditLogEntry.getActorRole() != null &&
                    auditLogEntry.getActorRole().equals("ROLE_ADMIN")) {

                adminActionCount++;
            }
        }


        return adminActionCount;

    }

}
