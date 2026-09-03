package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

import java.util.Map;

@Data
public class AdminRevenueReportsResponse {

    private Map<String, Double> revenueByMonth;

    private Map<String, Double> revenueByService;

    private Map<String, Double> revenueByCity;

}
