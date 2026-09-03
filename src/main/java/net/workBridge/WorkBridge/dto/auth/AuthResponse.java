package net.workBridge.WorkBridge.dto.auth;

import lombok.Data;

@Data
public class AuthResponse {

    private boolean success;

    private int status;

    private String message;

    private String userName;

    private String role;

    public AuthResponse(
            boolean success,
            int status,
            String message,
            String userName,
            String role
    ) {
        this.success = success;
        this.status = status;
        this.message = message;
        this.userName = userName;
        this.role = role;
    }
}
