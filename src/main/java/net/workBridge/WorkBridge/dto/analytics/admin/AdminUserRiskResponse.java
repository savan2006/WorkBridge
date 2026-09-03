package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminUserRiskResponse {

    private Long highCancellationUsers;

    private Long spamReports;

    private Long fakeRequests;

}
