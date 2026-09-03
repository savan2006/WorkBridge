package net.workBridge.WorkBridge.dto.admin;

import lombok.Data;

@Data
public class AdminRequestResponse {

    private String id;

    private String userName;

    private String serviceName;

    private String description;

    private String status;

    private Double workerPrice;

    private Double platformCharge;

    private Double finalPrice;

    private String acceptedWorkerId;

    private String workerName;

    private String createdAt;

    private String updatedAt;

    private Boolean otpVerified;

    private Boolean paymentCompleted;

    private Double rating;

    private String review;
}
