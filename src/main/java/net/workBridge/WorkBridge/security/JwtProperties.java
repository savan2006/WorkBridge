package net.workBridge.WorkBridge.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtProperties {

    @Value("${workbridge.jwt.secret}")
    private String secret;

    @Value("${workbridge.jwt.issuer:workbridge}")
    private String issuer;

    @Value("${workbridge.jwt.access-token-minutes:15}")
    private long accessTokenMinutes;

    @Value("${workbridge.jwt.refresh-token-days:7}")
    private long refreshTokenDays;


    public String getSecret() {
        return secret;
    }


    public String getIssuer() {
        return issuer;
    }


    public long getAccessTokenMinutes() {
        return accessTokenMinutes;
    }


    public long getRefreshTokenDays() {
        return refreshTokenDays;
    }
}
