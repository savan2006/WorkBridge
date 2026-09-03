package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminUserGrowthResponse {

    private Long newUsersToday;

    private Long weeklyUsers;

    private Long monthlyUsers;

    private Long yearlyUsers;

}
