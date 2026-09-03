package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminEarningsAnalyticsResponse {

    private Double platformEarnings;

    private Double workerEarnings;

    private Double averageJobPrice;

    private Double highestJobPrice;

    private Double lowestJobPrice;

}
