package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminRecentUserResponse {

    private String userId;

    private String userName;

    private String email;

    private LocalDateTime createdAt;

}
