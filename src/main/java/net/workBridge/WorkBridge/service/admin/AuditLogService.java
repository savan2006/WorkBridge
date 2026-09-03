package net.workBridge.WorkBridge.service.admin;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.dto.admin.AuditLogResponse;
import net.workBridge.WorkBridge.mapper.admin.AuditLogMapper;
import net.workBridge.WorkBridge.entity.admin.AuditLog;
import net.workBridge.WorkBridge.repository.admin.AuditLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class AuditLogService {

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private AuditLogMapper auditLogMapper;


    // ====================================================
    // CREATE AUDIT LOG
    // ====================================================

    public void log(
            String action,
            String entityType,
            String entityId,
            String description
    ) {

        /*
         * This method is now called as a side effect AFTER the real
         * business operation already succeeded — a payment already
         * captured, an account already created, a password already
         * reset. If writing the audit record itself throws (a
         * transient DB issue, a validation edge case), that must
         * never roll back or fail the operation it's describing.
         * Failing to WRITE history is a lesser problem than
         * corrupting the thing the history was supposed to record.
         */
        try {

            AuditLog auditLog =
                    new AuditLog();


            Authentication authentication =
                    SecurityContextHolder
                            .getContext()
                            .getAuthentication();


            if (authentication != null &&
                    authentication.isAuthenticated()) {

                auditLog.setActorUsername(
                        authentication.getName()
                );


                authentication.getAuthorities()
                        .stream()
                        .findFirst()
                        .ifPresent(
                                authority ->
                                        auditLog.setActorRole(
                                                authority.getAuthority()
                                        )
                        );

            } else {

                auditLog.setActorUsername(
                        "SYSTEM"
                );


                auditLog.setActorRole(
                        "SYSTEM"
                );
            }


            auditLog.setAction(
                    action
            );


            auditLog.setEntityType(
                    entityType
            );


            auditLog.setEntityId(
                    entityId
            );


            auditLog.setDescription(
                    description
            );


            auditLog.setIpAddress(
                    getClientIpAddress()
            );


            auditLog.setCreatedAt(
                    LocalDateTime.now()
            );


            auditLogRepository.save(
                    auditLog
            );

        } catch (Exception exception) {

            log.error(
                    "Failed to write audit log entry: action={}, entityType={}, entityId={}",
                    action,
                    entityType,
                    entityId,
                    exception
            );
        }
    }


    // ====================================================
    // GET ALL AUDIT LOGS
    // ====================================================

    public List<AuditLogResponse> getAllLogs() {

        return auditLogMapper.convertList(
                auditLogRepository
                        .findAllByOrderByCreatedAtDesc()
        );
    }


    // ====================================================
    // GET LOGS BY ACTOR
    // ====================================================

    public List<AuditLogResponse> getLogsByActor(
            String username
    ) {

        if (username == null ||
                username.isBlank()) {

            throw new IllegalArgumentException(
                    "Username is required"
            );
        }


        return auditLogMapper.convertList(
                auditLogRepository
                        .findByActorUsernameOrderByCreatedAtDesc(
                                username
                        )
        );
    }


    // ====================================================
    // GET LOGS BY ACTION
    // ====================================================

    public List<AuditLogResponse> getLogsByAction(
            String action
    ) {

        if (action == null ||
                action.isBlank()) {

            throw new IllegalArgumentException(
                    "Action is required"
            );
        }


        return auditLogMapper.convertList(
                auditLogRepository
                        .findByActionOrderByCreatedAtDesc(
                                action
                        )
        );
    }


    // ====================================================
    // GET LOGS BY ENTITY
    // ====================================================

    public List<AuditLogResponse> getLogsByEntity(
            String entityType,
            String entityId
    ) {

        if (entityType == null ||
                entityType.isBlank()) {

            throw new IllegalArgumentException(
                    "Entity type is required"
            );
        }


        if (entityId == null ||
                entityId.isBlank()) {

            throw new IllegalArgumentException(
                    "Entity ID is required"
            );
        }


        return auditLogMapper.convertList(
                auditLogRepository
                        .findByEntityTypeAndEntityIdOrderByCreatedAtDesc(
                                entityType,
                                entityId
                        )
        );
    }


    // ====================================================
    // CONVERT LIST
    // ====================================================

    // ====================================================
    // CONVERT
    // ====================================================

    // ====================================================
    // CLIENT IP
    // ====================================================

    private String getClientIpAddress() {

        try {

            ServletRequestAttributes attributes =
                    (ServletRequestAttributes)
                            RequestContextHolder
                                    .getRequestAttributes();


            if (attributes == null) {

                return "UNKNOWN";
            }


            HttpServletRequest request =
                    attributes.getRequest();


            String remoteAddress =
                    request.getRemoteAddr();


            if (remoteAddress == null ||
                    remoteAddress.isBlank()) {

                return "UNKNOWN";
            }


            return remoteAddress.trim();

        } catch (Exception exception) {

            return "UNKNOWN";
        }
    }
}
