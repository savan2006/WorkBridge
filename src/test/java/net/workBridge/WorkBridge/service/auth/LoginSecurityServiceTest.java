package net.workBridge.WorkBridge.service.auth;

import net.workBridge.WorkBridge.entity.auth.LoginAttempt;
import net.workBridge.WorkBridge.repository.auth.LoginAttemptRepository;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginSecurityServiceTest {

    @Mock
    private LoginAttemptRepository
            loginAttemptRepository;


    @Mock
    private MongoTemplate
            mongoTemplate;


    private LoginSecurityService
            loginSecurityService;


    @BeforeEach
    void setUp() {

        loginSecurityService =
                new LoginSecurityService(
                        loginAttemptRepository,
                        mongoTemplate
                );
    }


    // ====================================================
    // NO ATTEMPT
    // ====================================================

    @Test
    void isLoginBlocked_shouldReturnFalse_whenNoAttemptExists() {

        when(
                loginAttemptRepository
                        .findByUserNameAndIpAddress(
                                "savan",
                                "127.0.0.1"
                        )
        ).thenReturn(
                Optional.empty()
        );


        boolean result =
                loginSecurityService.isLoginBlocked(
                        "savan",
                        "127.0.0.1"
                );


        assertFalse(
                result
        );
    }


    // ====================================================
    // ACTIVE LOCK
    // ====================================================

    @Test
    void isLoginBlocked_shouldReturnTrue_whenLockIsActive() {

        LoginAttempt attempt =
                new LoginAttempt();


        attempt.setId(
                new ObjectId()
        );


        attempt.setUserName(
                "savan"
        );


        attempt.setIpAddress(
                "127.0.0.1"
        );


        attempt.setFailedAttempts(
                5
        );


        attempt.setLockedUntil(
                LocalDateTime.now()
                        .plusMinutes(10)
        );


        when(
                loginAttemptRepository
                        .findByUserNameAndIpAddress(
                                "savan",
                                "127.0.0.1"
                        )
        ).thenReturn(
                Optional.of(
                        attempt
                )
        );


        boolean result =
                loginSecurityService.isLoginBlocked(
                        "savan",
                        "127.0.0.1"
                );


        assertTrue(
                result
        );


        verify(
                mongoTemplate,
                never()
        ).updateFirst(
                any(),
                any(),
                eq(LoginAttempt.class)
        );
    }


    // ====================================================
    // EXPIRED LOCK
    // ====================================================

    @Test
    void isLoginBlocked_shouldResetExpiredLock() {

        LoginAttempt attempt =
                new LoginAttempt();


        attempt.setId(
                new ObjectId()
        );


        attempt.setLockedUntil(
                LocalDateTime.now()
                        .minusMinutes(1)
        );


        when(
                loginAttemptRepository
                        .findByUserNameAndIpAddress(
                                "savan",
                                "127.0.0.1"
                        )
        ).thenReturn(
                Optional.of(
                        attempt
                )
        );


        boolean result =
                loginSecurityService.isLoginBlocked(
                        "savan",
                        "127.0.0.1"
                );


        assertFalse(
                result
        );


        verify(
                mongoTemplate
        ).updateFirst(
                any(),
                any(),
                eq(LoginAttempt.class)
        );
    }


    // ====================================================
    // FAILED LOGIN INCREMENT
    // ====================================================

    @Test
    void recordFailedLogin_shouldUseAtomicIncrement() {

        LoginAttempt attempt =
                new LoginAttempt();


        attempt.setId(
                new ObjectId()
        );


        attempt.setUserName(
                "savan"
        );


        attempt.setIpAddress(
                "127.0.0.1"
        );


        attempt.setFailedAttempts(
                1
        );


        when(
                mongoTemplate.findAndModify(
                        any(),
                        any(),
                        any(
                                FindAndModifyOptions.class
                        ),
                        eq(LoginAttempt.class)
                )
        ).thenReturn(
                attempt
        );


        loginSecurityService.recordFailedLogin(
                "savan",
                "127.0.0.1"
        );


        verify(
                mongoTemplate
        ).findAndModify(
                any(),
                any(),
                any(
                        FindAndModifyOptions.class
                ),
                eq(LoginAttempt.class)
        );


        verify(
                mongoTemplate,
                never()
        ).save(
                any()
        );
    }


    // ====================================================
    // LOCK AFTER FIVE ATTEMPTS
    // ====================================================

    @Test
    void recordFailedLogin_shouldApplyLockAfterFiveAttempts() {

        LoginAttempt attempt =
                new LoginAttempt();


        attempt.setId(
                new ObjectId()
        );


        attempt.setUserName(
                "savan"
        );


        attempt.setIpAddress(
                "127.0.0.1"
        );


        attempt.setFailedAttempts(
                5
        );


        when(
                mongoTemplate.findAndModify(
                        any(),
                        any(),
                        any(
                                FindAndModifyOptions.class
                        ),
                        eq(LoginAttempt.class)
                )
        ).thenReturn(
                attempt
        );


        loginSecurityService.recordFailedLogin(
                "savan",
                "127.0.0.1"
        );


        verify(
                mongoTemplate
        ).updateFirst(
                any(),
                any(),
                eq(LoginAttempt.class)
        );
    }


    // ====================================================
    // CLEAR LOGIN ATTEMPTS
    // ====================================================

    @Test
    void clearFailedAttempts_shouldResetCounter() {

        loginSecurityService.clearFailedAttempts(
                "savan",
                "127.0.0.1"
        );


        verify(
                mongoTemplate
        ).updateFirst(
                any(),
                any(),
                eq(LoginAttempt.class)
        );
    }


    // ====================================================
    // NO REMAINING LOCK
    // ====================================================

    @Test
    void getRemainingLockMinutes_shouldReturnZero_whenNoLock() {

        when(
                loginAttemptRepository
                        .findByUserNameAndIpAddress(
                                "savan",
                                "127.0.0.1"
                        )
        ).thenReturn(
                Optional.empty()
        );


        long result =
                loginSecurityService
                        .getRemainingLockMinutes(
                                "savan",
                                "127.0.0.1"
                        );


        assertEquals(
                0,
                result
        );
    }


    // ====================================================
    // ACTIVE REMAINING LOCK
    // ====================================================

    @Test
    void getRemainingLockMinutes_shouldReturnPositiveValue() {

        LoginAttempt attempt =
                new LoginAttempt();


        attempt.setLockedUntil(
                LocalDateTime.now()
                        .plusMinutes(5)
        );


        when(
                loginAttemptRepository
                        .findByUserNameAndIpAddress(
                                "savan",
                                "127.0.0.1"
                        )
        ).thenReturn(
                Optional.of(
                        attempt
                )
        );


        long result =
                loginSecurityService
                        .getRemainingLockMinutes(
                                "savan",
                                "127.0.0.1"
                        );


        assertTrue(
                result >= 1
        );
    }


    // ====================================================
    // INVALID INPUT
    // ====================================================

    @Test
    void recordFailedLogin_shouldIgnoreBlankUserName() {

        loginSecurityService.recordFailedLogin(
                "",
                "127.0.0.1"
        );


        verifyNoInteractions(
                mongoTemplate
        );
    }
}