package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminPlatformHealthResponse {

    private Long activeUsers;

    private Long activeWorkers;

    private Long activeRequests;

}
