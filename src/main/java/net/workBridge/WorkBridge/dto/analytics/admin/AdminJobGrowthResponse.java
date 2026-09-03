package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminJobGrowthResponse {

    private Long completedJobs;

    private Long cancelledJobs;

    private Long closedJobs;

}
