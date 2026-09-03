package net.workBridge.WorkBridge.dto.request;

import lombok.Data;

@Data
public class UserRequestResponse {

    private String requestId;

    private String userName;

    private String serviceName;

    private String description;

    private String workerId;

    private String workerName;

    private String status;

    private Double workerPrice;

    private Double platformCharge;

    private Double finalPrice;

    private String createdAt;

    private String acceptedAt;

    private String workStartedAt;

    private String otpVerifiedAt;

    private String completedAt;

    private String updatedAt;

    private String paymentStatus;

    private Boolean paymentCompleted;
}
