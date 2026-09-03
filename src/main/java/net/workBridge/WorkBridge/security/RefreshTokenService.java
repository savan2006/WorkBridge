package net.workBridge.WorkBridge.security;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private static final String TOKEN_PREFIX =
            "workbridge:refresh:token:";

    private static final String USER_PREFIX =
            "workbridge:refresh:user:";

    private static final String USED_PREFIX =
            "workbridge:refresh:used:";


    private final StringRedisTemplate redisTemplate;

    private final JwtService jwtService;


    public RefreshTokenService(
            StringRedisTemplate redisTemplate,
            JwtService jwtService
    ) {
        this.redisTemplate =
                redisTemplate;

        this.jwtService =
                jwtService;
    }


    // ====================================================
    // SAVE REFRESH TOKEN
    // ====================================================

    public void save(
            String refreshToken,
            String userName,
            String role
    ) {

        validateInput(
                refreshToken,
                userName,
                role
        );


        String tokenHash =
                jwtService.hashRefreshToken(
                        refreshToken
                );


        String tokenKey =
                TOKEN_PREFIX +
                        tokenHash;


        String userKey =
                buildUserKey(
                        userName
                );


        /*
         * A family ID allows all tokens created during one login
         * chain to be identified together later.
         */
        String familyId =
                UUID.randomUUID()
                        .toString();


        saveInternal(
                tokenHash,
                userName,
                role,
                familyId
        );
    }


    // ====================================================
    // SAVE ROTATED TOKEN
    // ====================================================

    public void saveRotatedToken(
            String refreshToken,
            String userName,
            String role,
            String familyId
    ) {

        validateInput(
                refreshToken,
                userName,
                role
        );


        if (familyId == null ||
                familyId.isBlank()) {

            throw new IllegalArgumentException(
                    "Refresh token family ID is required."
            );
        }


        String tokenHash =
                jwtService.hashRefreshToken(
                        refreshToken
                );


        saveInternal(
                tokenHash,
                userName,
                role,
                familyId
        );
    }


    // ====================================================
    // CONSUME REFRESH TOKEN
    // ====================================================

    public RefreshTokenData consume(
            String refreshToken
    ) {

        if (refreshToken == null ||
                refreshToken.isBlank()) {

            return null;
        }


        String tokenHash =
                jwtService.hashRefreshToken(
                        refreshToken
                );


        String tokenKey =
                TOKEN_PREFIX +
                        tokenHash;


        /*
         * GETDEL is atomic.
         *
         * Two simultaneous refresh requests cannot both consume
         * the same Redis key successfully.
         */
        String storedValue =
                redisTemplate
                        .opsForValue()
                        .getAndDelete(
                                tokenKey
                        );


        if (storedValue == null) {

            /*
             * The token may have already been consumed.
             *
             * Check the short-lived replay marker.
             */
            String usedKey =
                    USED_PREFIX +
                            tokenHash;


            String usedValue =
                    redisTemplate
                            .opsForValue()
                            .get(
                                    usedKey
                            );


            if (usedValue == null) {

                return null;
            }


            String[] parts =
                    usedValue.split(
                            "\\|",
                            3
                    );


            if (parts.length != 3) {

                return null;
            }


            /*
             * Caller can use replay detection to revoke all
             * refresh tokens belonging to this account.
             */
            return new RefreshTokenData(
                    parts[0],
                    parts[1],
                    parts[2],
                    true
            );
        }


        redisTemplate
                .opsForSet()
                .remove(
                        buildUserKeyFromStoredValue(
                                storedValue
                        ),
                        tokenHash
                );


        String[] parts =
                storedValue.split(
                        "\\|",
                        3
                );


        if (parts.length != 3) {

            return null;
        }


        /*
         * Store a short-lived tombstone.
         *
         * This allows us to detect reuse of an already-consumed
         * refresh token.
         */
        Duration replayWindow =
                jwtService.getRefreshTokenLifetime();


        redisTemplate
                .opsForValue()
                .set(
                        USED_PREFIX +
                                tokenHash,
                        storedValue,
                        replayWindow
                );


        return new RefreshTokenData(
                parts[0],
                parts[1],
                parts[2],
                false
        );
    }


    // ====================================================
    // REVOKE ONE TOKEN
    // ====================================================

    public void revoke(
            String refreshToken
    ) {

        if (refreshToken == null ||
                refreshToken.isBlank()) {

            return;
        }


        String tokenHash =
                jwtService.hashRefreshToken(
                        refreshToken
                );


        String tokenKey =
                TOKEN_PREFIX +
                        tokenHash;


        String storedValue =
                redisTemplate
                        .opsForValue()
                        .getAndDelete(
                                tokenKey
                        );


        if (storedValue == null) {

            return;
        }


        redisTemplate
                .opsForSet()
                .remove(
                        buildUserKeyFromStoredValue(
                                storedValue
                        ),
                        tokenHash
                );
    }


    // ====================================================
    // REVOKE ALL USER TOKENS
    // ====================================================

    public void revokeAllForUser(
            String userName
    ) {

        if (userName == null ||
                userName.isBlank()) {

            return;
        }


        String userKey =
                buildUserKey(
                        userName
                );


        Set<String> tokenHashes =
                redisTemplate
                        .opsForSet()
                        .members(
                                userKey
                        );


        if (tokenHashes != null &&
                !tokenHashes.isEmpty()) {

            for (String tokenHash :
                    tokenHashes) {

                if (tokenHash == null ||
                        tokenHash.isBlank()) {

                    continue;
                }


                redisTemplate.delete(
                        TOKEN_PREFIX +
                                tokenHash
                );
            }
        }


        redisTemplate.delete(
                userKey
        );
    }


    // ====================================================
    // SAVE INTERNAL
    // ====================================================

    private void saveInternal(
            String tokenHash,
            String userName,
            String role,
            String familyId
    ) {

        String tokenKey =
                TOKEN_PREFIX +
                        tokenHash;


        String userKey =
                buildUserKey(
                        userName
                );


        String value =
                userName.trim() +
                        "|" +
                        role +
                        "|" +
                        familyId;


        Duration lifetime =
                jwtService.getRefreshTokenLifetime();


        redisTemplate
                .opsForValue()
                .set(
                        tokenKey,
                        value,
                        lifetime
                );


        redisTemplate
                .opsForSet()
                .add(
                        userKey,
                        tokenHash
                );


        redisTemplate.expire(
                userKey,
                lifetime
        );
    }


    // ====================================================
    // BUILD USER KEY
    // ====================================================

    private String buildUserKey(
            String userName
    ) {

        return USER_PREFIX +
                userName
                        .trim()
                        .toLowerCase();
    }


    // ====================================================
    // BUILD USER KEY FROM VALUE
    // ====================================================

    private String buildUserKeyFromStoredValue(
            String storedValue
    ) {

        String[] parts =
                storedValue.split(
                        "\\|",
                        3
                );


        if (parts.length < 1) {

            throw new IllegalArgumentException(
                    "Invalid refresh-token data."
            );
        }


        return buildUserKey(
                parts[0]
        );
    }


    // ====================================================
    // VALIDATE INPUT
    // ====================================================

    private void validateInput(
            String refreshToken,
            String userName,
            String role
    ) {

        if (refreshToken == null ||
                refreshToken.isBlank()) {

            throw new IllegalArgumentException(
                    "Refresh token is required."
            );
        }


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
    }


    // ====================================================
    // REFRESH TOKEN DATA
    // ====================================================

    public record RefreshTokenData(
            String userName,
            String role,
            String familyId,
            boolean replayDetected
    ) {
    }
}
