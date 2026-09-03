package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminSystemRiskResponse {

    private Long failedOtpAttempts;

    private Long failedLoginAttempts;

    private Long adminActivityLogs;

}
