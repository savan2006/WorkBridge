package net.workBridge.WorkBridge.dto.request;

import lombok.Data;

@Data
public class RequestTimelineResponse {

    private String requestId;

    private String userName;

    private String serviceName;

    private String workerId;

    private String status;

    private String createdAt;

    private String acceptedAt;

    private String otpSentAt;

    private String otpVerifiedAt;

    private String workStartedAt;

    private String completedAt;

    private String paymentStatus;

    private Boolean paymentCompleted;

    private String updatedAt;
}
