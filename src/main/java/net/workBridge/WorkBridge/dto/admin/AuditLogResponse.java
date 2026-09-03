package net.workBridge.WorkBridge.dto.admin;

import lombok.Data;

@Data
public class AuditLogResponse {

    private String id;

    private String actorUsername;

    private String actorRole;

    private String action;

    private String entityType;

    private String entityId;

    private String description;

    private String ipAddress;

    private String createdAt;
}
