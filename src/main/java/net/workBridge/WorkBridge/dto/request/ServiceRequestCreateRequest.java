package net.workBridge.WorkBridge.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ServiceRequestCreateRequest {

    @NotBlank(message = "Service name is required")
    @Size(max = 100, message = "Service name cannot exceed 100 characters")
    private String serviceName;

    @NotBlank(message = "Description is required")
    @Size(
            min = 5,
            max = 1000,
            message = "Description must be between 5 and 1000 characters"
    )
    private String description;
}
