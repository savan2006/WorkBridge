package net.workBridge.WorkBridge.controller.admin;

import net.workBridge.WorkBridge.dto.admin.AuditLogResponse;
import net.workBridge.WorkBridge.service.admin.AuditLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/audit")
public class AuditLogController {

    @Autowired
    private AuditLogService auditLogService;


    // ====================================================
    // ALL LOGS
    // ====================================================

    @GetMapping
    public ResponseEntity<List<AuditLogResponse>>
    getAllLogs() {

        return ResponseEntity.ok(
                auditLogService.getAllLogs()
        );
    }


    // ====================================================
    // LOGS BY ACTOR
    // ====================================================

    @GetMapping("/actor/{username}")
    public ResponseEntity<List<AuditLogResponse>>
    getLogsByActor(
            @PathVariable String username
    ) {

        return ResponseEntity.ok(
                auditLogService.getLogsByActor(
                        username
                )
        );
    }


    // ====================================================
    // LOGS BY ACTION
    // ====================================================

    @GetMapping("/action/{action}")
    public ResponseEntity<List<AuditLogResponse>>
    getLogsByAction(
            @PathVariable String action
    ) {

        return ResponseEntity.ok(
                auditLogService.getLogsByAction(
                        action
                )
        );
    }


    // ====================================================
    // LOGS BY ENTITY
    // ====================================================

    @GetMapping("/{entityType}/{entityId}")
    public ResponseEntity<List<AuditLogResponse>>
    getLogsByEntity(
            @PathVariable String entityType,
            @PathVariable String entityId
    ) {

        return ResponseEntity.ok(
                auditLogService.getLogsByEntity(
                        entityType,
                        entityId
                )
        );
    }
}
