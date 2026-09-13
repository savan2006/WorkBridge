package net.workBridge.WorkBridge.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtServiceTest {

    @Mock
    private JwtEncoder jwtEncoder;

    @Mock
    private JwtProperties jwtProperties;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private Jwt jwt;

    private JwtService jwtService;


    @BeforeEach
    void setUp() {

        lenient().when(
                redisTemplate
                        .opsForValue()
        ).thenReturn(
                valueOperations
        );


        lenient().when(
                jwtProperties
                        .getIssuer()
        ).thenReturn(
                "workbridge"
        );


        lenient().when(
                jwtProperties
                        .getAccessTokenMinutes()
        ).thenReturn(
                15L
        );


        lenient().when(
                jwtProperties
                        .getRefreshTokenDays()
        ).thenReturn(
                7L
        );


        jwtService =
                new JwtService(
                        jwtEncoder,
                        null,
                        jwtProperties,
                        redisTemplate
                );
    }


    // ====================================================
    // REFRESH TOKEN FORMAT
    // ====================================================

    @Test
    void createRefreshToken_shouldCreateNonEmptyToken() {

        String token =
                jwtService.createRefreshToken();


        assertNotNull(
                token
        );


        assertFalse(
                token.isBlank()
        );


        assertTrue(
                token.length() >= 80
        );
    }


    // ====================================================
    // REFRESH TOKEN RANDOMNESS
    // ====================================================

    @Test
    void createRefreshToken_shouldCreateDifferentTokens() {

        String first =
                jwtService.createRefreshToken();


        String second =
                jwtService.createRefreshToken();


        assertNotEquals(
                first,
                second
        );
    }


    // ====================================================
    // HASH
    // ====================================================

    @Test
    void hashRefreshToken_shouldBeDeterministic() {

        String token =
                "test-refresh-token";


        String firstHash =
                jwtService.hashRefreshToken(
                        token
                );


        String secondHash =
                jwtService.hashRefreshToken(
                        token
                );


        assertEquals(
                firstHash,
                secondHash
        );
    }


    // ====================================================
    // HASH DIFFERENT TOKENS
    // ====================================================

    @Test
    void hashRefreshToken_shouldProduceDifferentHashes() {

        String firstHash =
                jwtService.hashRefreshToken(
                        "token-one"
                );


        String secondHash =
                jwtService.hashRefreshToken(
                        "token-two"
                );


        assertNotEquals(
                firstHash,
                secondHash
        );
    }


    // ====================================================
    // REFRESH TOKEN LIFETIME
    // ====================================================

    @Test
    void getRefreshTokenLifetime_shouldReturnConfiguredDays() {

        Duration lifetime =
                jwtService
                        .getRefreshTokenLifetime();


        assertEquals(
                Duration.ofDays(7),
                lifetime
        );
    }


    // ====================================================
    // ACCESS TOKEN LIFETIME
    // ====================================================

    @Test
    void getAccessTokenLifetime_shouldReturnConfiguredMinutes() {

        Duration lifetime =
                jwtService
                        .getAccessTokenLifetime();


        assertEquals(
                Duration.ofMinutes(15),
                lifetime
        );
    }


    // ====================================================
    // ACCESS TOKEN CREATION
    // ====================================================

    @Test
    void createAccessToken_shouldUseConfiguredClaims() {

        when(
                jwtEncoder.encode(
                        any(
                                JwtEncoderParameters.class
                        )
                )
        ).thenReturn(
                jwt
        );


        when(
                jwt.getTokenValue()
        ).thenReturn(
                "access-token"
        );


        String token =
                jwtService.createAccessToken(
                        "savan",
                        "USER"
                );


        assertEquals(
                "access-token",
                token
        );


        verify(
                jwtEncoder
        ).encode(
                any(
                        JwtEncoderParameters.class
                )
        );
    }


    // ====================================================
    // INVALID USERNAME
    // ====================================================

    @Test
    void createAccessToken_shouldRejectBlankUsername() {

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        jwtService.createAccessToken(
                                "",
                                "USER"
                        )
        );
    }


    // ====================================================
    // INVALID ROLE
    // ====================================================

    @Test
    void createAccessToken_shouldRejectBlankRole() {

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        jwtService.createAccessToken(
                                "savan",
                                ""
                        )
        );
    }
}