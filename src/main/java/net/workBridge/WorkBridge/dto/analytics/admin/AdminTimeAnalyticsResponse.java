package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

import java.util.Map;

@Data
public class AdminTimeAnalyticsResponse {

    private Map<String, Long> monthlyServiceDemand;

    private Map<String, Long> dailyDemand;

    private Map<String, Long> yearlyDemand;

    private Integer peakServiceHour;

    private Long peakServiceHourRequests;

}
