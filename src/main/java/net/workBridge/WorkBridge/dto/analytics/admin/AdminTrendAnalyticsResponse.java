package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class AdminTrendAnalyticsResponse {

    private Map<Integer, Long> peakUsageHours;

    private Map<String, Long> peakBookingDays;

    private List<SeasonalTrend> seasonalTrends;


    // ----------------------------------------------------
    // Seasonal Trend
    // ----------------------------------------------------

    @Data
    public static class SeasonalTrend {

        private String month;

        private Long requests;

        public SeasonalTrend(
                String month,
                Long requests
        ) {

            this.month = month;
            this.requests = requests;

        }

    }

}
