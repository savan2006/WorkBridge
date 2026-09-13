package net.workBridge.WorkBridge.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private SetOperations<String, String> setOperations;

    @Mock
    private JwtService jwtService;

    private RefreshTokenService refreshTokenService;


    @BeforeEach
    void setUp() {

        lenient().when(
                redisTemplate
                        .opsForValue()
        ).thenReturn(
                valueOperations
        );


        lenient().when(
                redisTemplate
                        .opsForSet()
        ).thenReturn(
                setOperations
        );


        lenient().when(
                jwtService.hashRefreshToken(
                        anyString()
                )
        ).thenAnswer(
                invocation ->
                        "hash-" +
                                invocation
                                        .getArgument(
                                                0
                                        )
        );


        lenient().when(
                jwtService.getRefreshTokenLifetime()
        ).thenReturn(
                Duration.ofDays(7)
        );


        refreshTokenService =
                new RefreshTokenService(
                        redisTemplate,
                        jwtService
                );
    }


    // ====================================================
    // SAVE
    // ====================================================

    @Test
    void save_shouldStoreRefreshTokenData() {

        refreshTokenService.save(
                "refresh-token",
                "savan",
                "USER"
        );


        verify(
                valueOperations
        ).set(
                contains(
                        "workbridge:refresh:token:"
                ),
                contains(
                        "savan|USER|"
                ),
                eq(
                        Duration.ofDays(7)
                )
        );


        verify(
                setOperations
        ).add(
                contains(
                        "workbridge:refresh:user:"
                ),
                eq(
                        "hash-refresh-token"
                )
        );
    }


    // ====================================================
    // CONSUME
    // ====================================================

    @Test
    void consume_shouldReturnTokenData() {

        when(
                valueOperations.getAndDelete(
                        anyString()
                )
        ).thenReturn(
                "savan|USER|family-1"
        );


        RefreshTokenService.RefreshTokenData data =
                refreshTokenService.consume(
                        "refresh-token"
                );


        assertNotNull(
                data
        );


        assertEquals(
                "savan",
                data.userName()
        );


        assertEquals(
                "USER",
                data.role()
        );


        assertEquals(
                "family-1",
                data.familyId()
        );


        assertFalse(
                data.replayDetected()
        );
    }


    // ====================================================
    // INVALID TOKEN
    // ====================================================

    @Test
    void consume_shouldReturnNull_whenTokenDoesNotExist() {

        when(
                valueOperations.getAndDelete(
                        anyString()
                )
        ).thenReturn(
                null
        );


        when(
                valueOperations.get(
                        anyString()
                )
        ).thenReturn(
                null
        );


        RefreshTokenService.RefreshTokenData data =
                refreshTokenService.consume(
                        "missing-token"
                );


        assertNull(
                data
        );
    }


    // ====================================================
    // REPLAY
    // ====================================================

    @Test
    void consume_shouldDetectPreviouslyUsedToken() {

        when(
                valueOperations.getAndDelete(
                        anyString()
                )
        ).thenReturn(
                null
        );


        when(
                valueOperations.get(
                        anyString()
                )
        ).thenReturn(
                "savan|USER|family-1"
        );


        RefreshTokenService.RefreshTokenData data =
                refreshTokenService.consume(
                        "replayed-token"
                );


        assertNotNull(
                data
        );


        assertTrue(
                data.replayDetected()
        );


        assertEquals(
                "savan",
                data.userName()
        );


        assertEquals(
                "USER",
                data.role()
        );


        assertEquals(
                "family-1",
                data.familyId()
        );
    }


    // ====================================================
    // REVOKE
    // ====================================================

    @Test
    void revoke_shouldDeleteRefreshToken() {

        when(
                valueOperations.getAndDelete(
                        anyString()
                )
        ).thenReturn(
                "savan|USER|family-1"
        );


        refreshTokenService.revoke(
                "refresh-token"
        );


        verify(
                valueOperations
        ).getAndDelete(
                anyString()
        );


        verify(
                setOperations
        ).remove(
                contains(
                        "workbridge:refresh:user:"
                ),
                eq(
                        "hash-refresh-token"
                )
        );
    }


    // ====================================================
    // REVOKE ALL
    // ====================================================

    @Test
    void revokeAllForUser_shouldDeleteAllKnownTokens() {

        when(
                setOperations.members(
                        contains(
                                "workbridge:refresh:user:"
                        )
                )
        ).thenReturn(
                Set.of(
                        "hash-one",
                        "hash-two"
                )
        );


        refreshTokenService.revokeAllForUser(
                "savan"
        );


        verify(
                redisTemplate
        ).delete(
                "workbridge:refresh:token:hash-one"
        );


        verify(
                redisTemplate
        ).delete(
                "workbridge:refresh:token:hash-two"
        );


        verify(
                redisTemplate
        ).delete(
                contains(
                        "workbridge:refresh:user:"
                )
        );
    }
}