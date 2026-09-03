package net.workBridge.WorkBridge.dto.request;

import lombok.Data;

@Data
public class ServiceRequestCreateResponse {

    private String requestId;

    private String userName;

    private String serviceName;

    private String description;

    private String status;

    private String createdAt;

    private String updatedAt;
}
