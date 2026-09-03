package net.workBridge.WorkBridge.security;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.UUID;

@Service
public class JwtService {

    private static final String REVOKED_TOKEN_PREFIX =
            "workbridge:jwt:revoked:";

    private static final String USER_REVOKED_BEFORE_PREFIX =
            "workbridge:jwt:user-revoked-before:";


    private final JwtEncoder jwtEncoder;

    private final JwtDecoder jwtDecoder;

    private final JwtProperties jwtProperties;

    private final StringRedisTemplate redisTemplate;

    private final SecureRandom secureRandom =
            new SecureRandom();


    public JwtService(
            JwtEncoder jwtEncoder,
            JwtDecoder jwtDecoder,
            JwtProperties jwtProperties,
            StringRedisTemplate redisTemplate
    ) {
        this.jwtEncoder =
                jwtEncoder;

        this.jwtDecoder =
                jwtDecoder;

        this.jwtProperties =
                jwtProperties;

        this.redisTemplate =
                redisTemplate;
    }


    // ====================================================
    // CREATE ACCESS TOKEN
    // ====================================================

    public String createAccessToken(
            String userName,
            String role
    ) {

        if (userName == null ||
                userName.isBlank()) {

            throw new IllegalArgumentException(
                    "Username is required."
            );
        }


        if (role == null ||
                role.isBlank()) {

            throw new IllegalArgumentException(
                    "Role is required."
            );
        }


        Instant issuedAt =
                Instant.now();


        Instant expiresAt =
                issuedAt.plus(
                        jwtProperties
                                .getAccessTokenMinutes(),
                        ChronoUnit.MINUTES
                );


        String jti =
                UUID.randomUUID()
                        .toString();


        JwtClaimsSet claims =
                JwtClaimsSet.builder()
                        .issuer(
                                jwtProperties
                                        .getIssuer()
                        )
                        .subject(
                                userName
                        )
                        .claim(
                                "role",
                                normalizeRole(role)
                        )
                        .issuedAt(
                                issuedAt
                        )
                        .expiresAt(
                                expiresAt
                        )
                        .id(
                                jti
                        )
                        .build();


        return jwtEncoder
                .encode(
                        JwtEncoderParameters
                                .from(
                                        claims
                                )
                )
                .getTokenValue();
    }


    // ====================================================
    // DECODE ACCESS TOKEN
    // ====================================================

    public Jwt decode(
            String token
    ) {

        return jwtDecoder.decode(
                token
        );
    }


    // ====================================================
    // REVOKE ONE ACCESS TOKEN
    // ====================================================

    public void revokeAccessToken(
            String token
    ) {

        Jwt jwt =
                decode(
                        token
                );


        String jti =
                jwt.getId();


        Instant expiresAt =
                jwt.getExpiresAt();


        if (jti == null ||
                jti.isBlank() ||
                expiresAt == null) {

            return;
        }


        long seconds =
                Duration.between(
                        Instant.now(),
                        expiresAt
                ).getSeconds();


        if (seconds <= 0) {

            return;
        }


        redisTemplate
                .opsForValue()
                .set(
                        REVOKED_TOKEN_PREFIX +
                                jti,
                        "1",
                        Duration.ofSeconds(
                                seconds
                        )
                );
    }


    // ====================================================
    // REVOKE ALL ACCESS TOKENS FOR ACCOUNT
    // ====================================================

    public void revokeAccessTokensBefore(
            String userName,
            Instant revokedBefore
    ) {

        if (userName == null ||
                userName.isBlank() ||
                revokedBefore == null) {

            return;
        }


        /*
         * The marker only needs to live slightly longer than the
         * maximum access-token lifetime.
         */
        Duration markerLifetime =
                jwtServiceMarkerLifetime();


        redisTemplate
                .opsForValue()
                .set(
                        buildUserRevokedBeforeKey(
                                userName
                        ),
                        String.valueOf(
                                revokedBefore.toEpochMilli()
                        ),
                        markerLifetime
                );
    }


    // ====================================================
    // CHECK ONE ACCESS TOKEN
    // ====================================================

    public boolean isAccessTokenRevoked(
            String jti
    ) {

        if (jti == null ||
                jti.isBlank()) {

            return true;
        }


        return Boolean.TRUE.equals(
                redisTemplate
                        .hasKey(
                                REVOKED_TOKEN_PREFIX +
                                        jti
                        )
        );
    }


    // ====================================================
    // CHECK ACCOUNT-WIDE REVOCATION
    // ====================================================

    public boolean isAccessTokenIssuedBeforeRevocation(
            String userName,
            Instant issuedAt
    ) {

        if (userName == null ||
                userName.isBlank() ||
                issuedAt == null) {

            return true;
        }


        String value =
                redisTemplate
                        .opsForValue()
                        .get(
                                buildUserRevokedBeforeKey(
                                        userName
                                )
                        );


        if (value == null ||
                value.isBlank()) {

            return false;
        }


        try {

            long revokedBeforeMillis =
                    Long.parseLong(
                            value
                    );


            return issuedAt.toEpochMilli()
                    <= revokedBeforeMillis;

        } catch (NumberFormatException exception) {

            /*
             * Fail closed when security state is corrupt.
             */
            return true;
        }
    }


    // ====================================================
    // CREATE REFRESH TOKEN
    // ====================================================

    public String createRefreshToken() {

        byte[] randomBytes =
                new byte[64];


        secureRandom.nextBytes(
                randomBytes
        );


        return Base64
                .getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        randomBytes
                );
    }


    // ====================================================
    // HASH REFRESH TOKEN
    // ====================================================

    public String hashRefreshToken(
            String refreshToken
    ) {

        if (refreshToken == null ||
                refreshToken.isBlank()) {

            throw new IllegalArgumentException(
                    "Refresh token is required."
            );
        }


        try {

            MessageDigest digest =
                    MessageDigest.getInstance(
                            "SHA-256"
                    );


            byte[] hash =
                    digest.digest(
                            refreshToken
                                    .getBytes(
                                            StandardCharsets.UTF_8
                                    )
                    );


            return Base64
                    .getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(
                            hash
                    );

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Unable to hash refresh token.",
                    exception
            );
        }
    }


    // ====================================================
    // REFRESH TOKEN LIFETIME
    // ====================================================

    public Duration getRefreshTokenLifetime() {

        return Duration.ofDays(
                jwtProperties
                        .getRefreshTokenDays()
        );
    }


    // ====================================================
    // ACCESS TOKEN LIFETIME
    // ====================================================

    public Duration getAccessTokenLifetime() {

        return Duration.ofMinutes(
                jwtProperties
                        .getAccessTokenMinutes()
        );
    }


    // ====================================================
    // REVOCATION MARKER LIFETIME
    // ====================================================

    private Duration jwtServiceMarkerLifetime() {

        return Duration.ofMinutes(
                jwtProperties
                        .getAccessTokenMinutes()
                        + 5
        );
    }


    // ====================================================
    // USER REVOCATION KEY
    // ====================================================

    private String buildUserRevokedBeforeKey(
            String userName
    ) {

        return USER_REVOKED_BEFORE_PREFIX +
                userName
                        .trim()
                        .toLowerCase();
    }


    // ====================================================
    // NORMALIZE ROLE
    // ====================================================

    private String normalizeRole(
            String role
    ) {

        if (role.startsWith("ROLE_")) {

            return role.substring(
                    5
            );
        }


        return role;
    }
}
