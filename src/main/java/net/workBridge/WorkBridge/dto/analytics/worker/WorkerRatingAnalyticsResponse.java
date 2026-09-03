package net.workBridge.WorkBridge.dto.analytics.worker;

import lombok.Data;

import java.util.List;

@Data
public class WorkerRatingAnalyticsResponse {

    private Double averageRating;

    private Integer totalReviews;

    private List<String> latestReviews;

    private Double ratingTrend;

}
