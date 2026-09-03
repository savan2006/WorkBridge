package net.workBridge.WorkBridge.dto.admin;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AdminUpdateRequest {

    private String userName;

    @Size(
            min = 6,
            message = "Password must contain at least 6 characters"
    )
    private String password;
}
