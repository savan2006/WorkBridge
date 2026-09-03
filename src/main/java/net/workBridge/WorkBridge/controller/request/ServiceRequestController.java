package net.workBridge.WorkBridge.controller.request;

import jakarta.validation.Valid;
import net.workBridge.WorkBridge.dto.request.ServiceRequestCreateRequest;
import net.workBridge.WorkBridge.dto.request.ServiceRequestResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.dto.common.ApiResponse;
import net.workBridge.WorkBridge.service.request.ServiceRequestService;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/request")
public class ServiceRequestController {

    @Autowired
    private ServiceRequestService serviceRequestService;


    // ====================================================
    // CREATE SERVICE REQUEST
    // ====================================================

    @PostMapping("/service-request")
    public ResponseEntity<
            ApiResponse<ServiceRequestResponse>>
    addServiceRequest(
            @Valid
            @RequestBody
            ServiceRequestCreateRequest request
    ) {

        String userName =
                getAuthenticatedUserName();


        ServiceRequest savedRequest =
                serviceRequestService.createServiceRequest(
                        request,
                        userName
                );


        ServiceRequestResponse response =
                ServiceRequestResponse.from(
                        savedRequest
                );


        return ResponseEntity
                .status(
                        HttpStatus.CREATED
                )
                .body(
                        new ApiResponse<>(
                                true,
                                201,
                                "Service request created successfully",
                                response
                        )
                );
    }


    // ====================================================
    // CANCEL SERVICE REQUEST
    // ====================================================

    @DeleteMapping(
            "/service-request/{requestId}/cancel"
    )
    public ResponseEntity<ApiResponse<Void>>
    cancelServiceRequest(
            @PathVariable String requestId
    ) {

        String userName =
                getAuthenticatedUserName();


        ObjectId objectId;


        try {

            objectId =
                    new ObjectId(
                            requestId
                    );

        } catch (IllegalArgumentException exception) {

            throw new IllegalArgumentException(
                    "Invalid request ID"
            );
        }


        serviceRequestService.cancelRequest(
                objectId,
                userName
        );


        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        200,
                        "Service request cancelled successfully",
                        null
                )
        );
    }


    // ====================================================
    // AUTHENTICATED USERNAME
    // ====================================================

    private String getAuthenticatedUserName() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();


        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new SecurityException(
                    "Authentication is required"
            );
        }


        return authentication.getName();
    }
}
