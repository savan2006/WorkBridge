package net.workBridge.WorkBridge.dto.analytics.publicapi;

import lombok.Data;

@Data
public class RatingDistributionResponse {

    private Integer rating;

    private Long totalReviews;

    private Double percentage;

}
