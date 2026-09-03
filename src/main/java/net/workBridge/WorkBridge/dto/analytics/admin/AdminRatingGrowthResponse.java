package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

@Data
public class AdminRatingGrowthResponse {

    private Long totalReviews;

    private Double averageRating;

    private Long ratingGrowth;

}
