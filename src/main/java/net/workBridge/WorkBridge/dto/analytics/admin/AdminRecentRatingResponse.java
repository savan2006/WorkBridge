package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminRecentRatingResponse {

    private String ratingId;

    private String workerId;

    private String userName;

    private Integer rating;

    private String review;

    private LocalDateTime createdAt;

}
