package net.workBridge.WorkBridge.dto.admin;

import lombok.Data;

@Data
public class AdminReviewResponse {

    private String reviewId;

    private String requestId;

    private String workerId;

    private String workerName;

    private String userName;

    private Integer rating;

    private String review;

    private String createdAt;

}
