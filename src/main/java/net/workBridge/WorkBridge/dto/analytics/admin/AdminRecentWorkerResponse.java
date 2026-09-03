package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminRecentWorkerResponse {

    private String workerId;

    private String userName;

    private String profession;

    private Boolean verified;

    private Boolean available;

    private LocalDateTime createdAt;

}
