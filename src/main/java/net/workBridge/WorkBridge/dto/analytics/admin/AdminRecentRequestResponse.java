package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminRecentRequestResponse {

    private String requestId;

    private String userName;

    private String serviceName;

    private String status;

    private LocalDateTime createdAt;

}
