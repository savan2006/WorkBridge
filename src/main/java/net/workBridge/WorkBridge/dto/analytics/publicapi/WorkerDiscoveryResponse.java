package net.workBridge.WorkBridge.dto.analytics.publicapi;

import lombok.Data;

@Data
public class WorkerDiscoveryResponse {

    private String workerId;

    private String userName;

    private String profession;

    private Integer experience;

    private Double averageRating;

    private Integer totalReviews;

    private Integer completedJobs;

    private Boolean verified;

    private Boolean available;

    private String city;

    // Distance from logged-in user (KM)
    private Double distance;
}
