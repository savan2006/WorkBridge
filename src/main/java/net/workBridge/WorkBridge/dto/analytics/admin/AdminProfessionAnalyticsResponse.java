package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminProfessionAnalyticsResponse {

    private String mostPopularProfession;

    private Long mostPopularCount;

    private String leastPopularProfession;

    private Long leastPopularCount;

}
