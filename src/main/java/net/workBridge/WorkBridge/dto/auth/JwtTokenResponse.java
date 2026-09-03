package net.workBridge.WorkBridge.dto.auth;

import lombok.Data;

@Data
public class JwtTokenResponse {

    private boolean success;

    private int status;

    private String message;

    private String tokenType;

    private String accessToken;

    private String refreshToken;

    private long expiresIn;

    private String userName;

    private String role;


    public JwtTokenResponse(
            boolean success,
            int status,
            String message,
            String tokenType,
            String accessToken,
            String refreshToken,
            long expiresIn,
            String userName,
            String role
    ) {
        this.success =
                success;

        this.status =
                status;

        this.message =
                message;

        this.tokenType =
                tokenType;

        this.accessToken =
                accessToken;

        this.refreshToken =
                refreshToken;

        this.expiresIn =
                expiresIn;

        this.userName =
                userName;

        this.role =
                role;
    }
}
