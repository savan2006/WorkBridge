package net.workBridge.WorkBridge.dto.request;

import lombok.Data;
import lombok.NoArgsConstructor;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;

@Data
@NoArgsConstructor
public class ServiceRequestResponse {

    private String requestId;

    private String userName;

    private String serviceName;

    private String description;

    private String acceptedWorkerId;

    private String workerName;

    private String status;

    private Double workerPrice;

    private Double platformCharge;

    private Double finalPrice;

    private String acceptedAt;

    private String workStartedAt;

    private String completedAt;

    private String createdAt;

    private String updatedAt;

    private String paymentStatus;

    private Boolean paymentCompleted;


    // ====================================================
    // ENTITY → RESPONSE
    // ====================================================

    public static ServiceRequestResponse from(
            ServiceRequest request
    ) {

        if (request == null) {

            return null;
        }


        ServiceRequestResponse response =
                new ServiceRequestResponse();


        if (request.getId() != null) {

            response.setRequestId(
                    request.getId()
                            .toHexString()
            );
        }


        response.setUserName(
                request.getUserName()
        );


        response.setServiceName(
                request.getServiceName()
        );


        response.setDescription(
                request.getDescription()
        );


        if (request.getAcceptedWorkerId()
                != null) {

            response.setAcceptedWorkerId(
                    request.getAcceptedWorkerId()
                            .toHexString()
            );
        }


        response.setWorkerName(
                request.getWorkerName()
        );


        if (request.getStatus() != null) {

            response.setStatus(
                    request.getStatus()
                            .name()
            );
        }


        response.setWorkerPrice(
                request.getWorkerPrice()
        );


        response.setPlatformCharge(
                request.getPlatformCharge()
        );


        response.setFinalPrice(
                request.getFinalPrice()
        );


        if (request.getAcceptedAt()
                != null) {

            response.setAcceptedAt(
                    request.getAcceptedAt()
                            .toString()
            );
        }


        if (request.getWorkStartedAt()
                != null) {

            response.setWorkStartedAt(
                    request.getWorkStartedAt()
                            .toString()
            );
        }


        if (request.getCompletedAt()
                != null) {

            response.setCompletedAt(
                    request.getCompletedAt()
                            .toString()
            );
        }


        if (request.getCreatedAt()
                != null) {

            response.setCreatedAt(
                    request.getCreatedAt()
                            .toString()
            );
        }


        if (request.getUpdatedAt()
                != null) {

            response.setUpdatedAt(
                    request.getUpdatedAt()
                            .toString()
            );
        }


        response.setPaymentStatus(
                request.getPaymentStatus()
        );


        response.setPaymentCompleted(
                "SUCCESS".equalsIgnoreCase(
                        request.getPaymentStatus()
                )
        );


        return response;
    }
}
