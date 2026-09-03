package net.workBridge.WorkBridge.dto.worker;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class WorkerArrivalRequest {

    @NotBlank(message = "Request ID is required")
    private String requestId;

}
