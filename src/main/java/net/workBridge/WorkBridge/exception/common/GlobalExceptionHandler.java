package net.workBridge.WorkBridge.exception.common;

import lombok.extern.slf4j.Slf4j;
import net.workBridge.WorkBridge.dto.common.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // ====================================================
    // RESOURCE NOT FOUND
    // ====================================================

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>>
    handleResourceNotFound(
            ResourceNotFoundException exception
    ) {

        log.info(
                "Resource not found: {}",
                exception.getMessage()
        );

        return ResponseEntity
                .status(
                        HttpStatus.NOT_FOUND
                )
                .body(
                        new ApiResponse<>(
                                false,
                                404,
                                exception.getMessage(),
                                null
                        )
                );
    }


    // ====================================================
    // DUPLICATE USERNAME
    // ====================================================

    @ExceptionHandler(DuplicateUsernameException.class)
    public ResponseEntity<ApiResponse<Void>>
    handleDuplicateUsername(
            DuplicateUsernameException exception
    ) {

        log.warn(
                "Duplicate username rejected during signup: {}",
                exception.getMessage()
        );

        return ResponseEntity
                .status(
                        HttpStatus.CONFLICT
                )
                .body(
                        new ApiResponse<>(
                                false,
                                409,
                                exception.getMessage(),
                                null
                        )
                );
    }


    // ====================================================
    // REQUEST ALREADY ACCEPTED
    // ====================================================

    @ExceptionHandler(RequestAlreadyAcceptedException.class)
    public ResponseEntity<ApiResponse<Void>>
    handleRequestAlreadyAccepted(
            RequestAlreadyAcceptedException exception
    ) {

        return ResponseEntity
                .status(
                        HttpStatus.CONFLICT
                )
                .body(
                        new ApiResponse<>(
                                false,
                                409,
                                exception.getMessage(),
                                null
                        )
                );
    }


    // ====================================================
    // SECURITY EXCEPTION
    // ====================================================

    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<ApiResponse<Void>>
    handleSecurityException(
            SecurityException exception
    ) {

        return ResponseEntity
                .status(
                        HttpStatus.FORBIDDEN
                )
                .body(
                        new ApiResponse<>(
                                false,
                                403,
                                exception.getMessage(),
                                null
                        )
                );
    }


    // ====================================================
    // ILLEGAL ARGUMENT
    // ====================================================

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>>
    handleIllegalArgument(
            IllegalArgumentException exception
    ) {

        return ResponseEntity
                .status(
                        HttpStatus.BAD_REQUEST
                )
                .body(
                        new ApiResponse<>(
                                false,
                                400,
                                exception.getMessage(),
                                null
                        )
                );
    }


    // ====================================================
    // ILLEGAL STATE
    // ====================================================

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiResponse<Void>>
    handleIllegalState(
            IllegalStateException exception
    ) {

        return ResponseEntity
                .status(
                        HttpStatus.CONFLICT
                )
                .body(
                        new ApiResponse<>(
                                false,
                                409,
                                exception.getMessage(),
                                null
                        )
                );
    }


    // ====================================================
    // INVALID INPUT / MALFORMED REQUEST
    // ====================================================

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>>
    handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception
    ) {

        String message = exception.getBindingResult()
                .getAllErrors()
                .stream()
                .findFirst()
                .map(error -> error instanceof FieldError fieldError
                        ? fieldError.getDefaultMessage()
                        : error.getDefaultMessage())
                .orElse("Invalid request payload.");

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(
                        new ApiResponse<>(
                                false,
                                400,
                                message,
                                null
                        )
                );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>>
    handleHttpMessageNotReadable(
            HttpMessageNotReadableException exception
    ) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(
                        new ApiResponse<>(
                                false,
                                400,
                                "Request body is missing or malformed.",
                                null
                        )
                );
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>>
    handleMissingParameter(
            MissingServletRequestParameterException exception
    ) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(
                        new ApiResponse<>(
                                false,
                                400,
                                "Missing required parameter: " + exception.getParameterName(),
                                null
                        )
                );
    }


    // ====================================================
    // GENERAL EXCEPTION
    // ====================================================

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>>
    handleGeneralException(
            Exception exception
    ) {

        /*
         * Log the complete exception internally.
         *
         * Do not expose the exception message or stack trace
         * to the API client because it may contain implementation
         * details or sensitive information.
         */
        log.error(
                "Unhandled server exception",
                exception
        );


        return ResponseEntity
                .status(
                        HttpStatus.INTERNAL_SERVER_ERROR
                )
                .body(
                        new ApiResponse<>(
                                false,
                                500,
                                "Something went wrong on the server.",
                                null
                        )
                );
    }
}
