package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminPricingAnalyticsResponse {

    private Double averageServicePrice;

    private Double highestServicePrice;

    private Double lowestServicePrice;

}
