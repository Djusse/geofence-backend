package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.exception.AlertNotFoundException;
import com.yowyob.geofence.domain.exception.InactiveAccountException;
import com.yowyob.geofence.domain.exception.SuspendedAccountException;
import com.yowyob.geofence.domain.exception.InvalidCredentialsException;
import com.yowyob.geofence.domain.exception.SuperAdminLimitExceededException;
import com.yowyob.geofence.domain.exception.UserAlreadyExistsException;
import com.yowyob.geofence.domain.exception.UserNotFoundException;
import com.yowyob.geofence.domain.exception.SubscriptionNotFoundException;
import com.yowyob.geofence.domain.exception.PlatformLimitExceededException;
import com.yowyob.geofence.domain.exception.PlatformAlreadyExistsException;
import com.yowyob.geofence.domain.exception.PlatformNotFoundException;
import com.yowyob.geofence.domain.exception.PlatformObjectNotFoundException;
import com.yowyob.geofence.domain.exception.PlatformObjectLimitExceededException;
import com.yowyob.geofence.domain.exception.PlatformObjectAlreadyExistsException;
import com.yowyob.geofence.domain.exception.InactivePlatformException;
import com.yowyob.geofence.domain.exception.InactivePlatformObjectException;
import com.yowyob.geofence.domain.exception.DeviceNotFoundException;
import com.yowyob.geofence.domain.exception.ParameterNotFoundException;
import com.yowyob.geofence.domain.exception.RuleNotFoundException;
import com.yowyob.geofence.domain.exception.RuleTypeConflictException;
import com.yowyob.geofence.domain.exception.DuplicatePossibleValueException;
import com.yowyob.geofence.domain.exception.ParameterTypeMismatchException;
import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;
import com.yowyob.geofence.domain.exception.ObjectImageNotFoundException;
import com.yowyob.geofence.domain.exception.ImageLimitExceededException;
import com.yowyob.geofence.domain.exception.ImageTooLargeException;
import com.yowyob.geofence.domain.exception.UnsupportedImageTypeException;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.ErrorResponse;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ServerWebExchange;

import java.time.Instant;

/**
 * Centralized HTTP exception mapping.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleUserAlreadyExists(
            UserAlreadyExistsException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "USER_ALREADY_EXISTS", exception.getMessage(), exchange);
    }

    @ExceptionHandler(SuperAdminLimitExceededException.class)
    public ResponseEntity<ErrorResponse> handleSuperAdminLimit(
            SuperAdminLimitExceededException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "SUPER_ADMIN_LIMIT_EXCEEDED", exception.getMessage(), exchange);
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserNotFound(
            UserNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", exception.getMessage(), exchange);
    }

    @ExceptionHandler(SubscriptionNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleSubscriptionNotFound(
            SubscriptionNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "ACTIVE_SUBSCRIPTION_NOT_FOUND", exception.getMessage(), exchange);
    }

    @ExceptionHandler(PlatformLimitExceededException.class)
    public ResponseEntity<ErrorResponse> handlePlatformLimitExceeded(
            PlatformLimitExceededException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "PLATFORM_LIMIT_EXCEEDED", exception.getMessage(), exchange);
    }

    @ExceptionHandler(PlatformAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handlePlatformAlreadyExists(
            PlatformAlreadyExistsException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "PLATFORM_ALREADY_EXISTS", exception.getMessage(), exchange);
    }

    @ExceptionHandler(PlatformNotFoundException.class)
    public ResponseEntity<ErrorResponse> handlePlatformNotFound(
            PlatformNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "PLATFORM_NOT_FOUND", exception.getMessage(), exchange);
    }

    @ExceptionHandler(PlatformObjectLimitExceededException.class)
    public ResponseEntity<ErrorResponse> handlePlatformObjectLimitExceeded(
            PlatformObjectLimitExceededException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "OBJECT_LIMIT_EXCEEDED", exception.getMessage(), exchange);
    }

    @ExceptionHandler(PlatformObjectAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handlePlatformObjectAlreadyExists(
            PlatformObjectAlreadyExistsException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "OBJECT_ALREADY_EXISTS", exception.getMessage(), exchange);
    }

    @ExceptionHandler(PlatformObjectNotFoundException.class)
    public ResponseEntity<ErrorResponse> handlePlatformObjectNotFound(
            PlatformObjectNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "OBJECT_NOT_FOUND", exception.getMessage(), exchange);
    }

    @ExceptionHandler(DeviceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleDeviceNotFound(
            DeviceNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "DEVICE_NOT_FOUND", exception.getMessage(), exchange);
    }

    @ExceptionHandler(ParameterNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleParameterNotFound(
            ParameterNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "PARAMETER_NOT_FOUND", exception.getMessage(), exchange);
    }

    @ExceptionHandler({InactivePlatformException.class, InactivePlatformObjectException.class})
    public ResponseEntity<ErrorResponse> handleInactiveResource(
            RuntimeException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "INACTIVE_RESOURCE", exception.getMessage(), exchange);
    }

    @ExceptionHandler(AlertNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleAlertNotFound(
            AlertNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "ALERT_NOT_FOUND", exception.getMessage(), exchange);
    }

    @ExceptionHandler(RuleNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleRuleNotFound(
            RuleNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "RULE_NOT_FOUND", exception.getMessage(), exchange);
    }

    @ExceptionHandler(RuleTypeConflictException.class)
    public ResponseEntity<ErrorResponse> handleRuleTypeConflict(
            RuleTypeConflictException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "RULE_TYPE_ALREADY_CONFIGURED", exception.getMessage(), exchange);
    }

    @ExceptionHandler(DuplicatePossibleValueException.class)
    public ResponseEntity<ErrorResponse> handleDuplicatePossibleValue(
            DuplicatePossibleValueException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "POSSIBLE_VALUE_ALREADY_EXISTS", exception.getMessage(), exchange);
    }

    @ExceptionHandler(ParameterTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleParameterTypeMismatch(
            ParameterTypeMismatchException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.BAD_REQUEST, "PARAMETER_TYPE_MISMATCH", exception.getMessage(), exchange);
    }

    @ExceptionHandler(InvalidRuleConfigurationException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRuleConfiguration(
            InvalidRuleConfigurationException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.BAD_REQUEST, "INVALID_RULE_CONFIGURATION", exception.getMessage(), exchange);
    }

    @ExceptionHandler(ObjectImageNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleObjectImageNotFound(
            ObjectImageNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "IMAGE_NOT_FOUND", exception.getMessage(), exchange);
    }

    @ExceptionHandler(ImageLimitExceededException.class)
    public ResponseEntity<ErrorResponse> handleImageLimitExceeded(
            ImageLimitExceededException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "IMAGE_LIMIT_EXCEEDED", exception.getMessage(), exchange);
    }

    @ExceptionHandler(UnsupportedImageTypeException.class)
    public ResponseEntity<ErrorResponse> handleUnsupportedImageType(
            UnsupportedImageTypeException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_IMAGE_TYPE", exception.getMessage(), exchange);
    }

    @ExceptionHandler(ImageTooLargeException.class)
    public ResponseEntity<ErrorResponse> handleImageTooLarge(
            ImageTooLargeException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.valueOf(413), "IMAGE_TOO_LARGE", exception.getMessage(), exchange);
    }

    @ExceptionHandler({InvalidCredentialsException.class, InactiveAccountException.class, SuspendedAccountException.class})
    public ResponseEntity<ErrorResponse> handleUnauthorized(
            RuntimeException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_ERROR", exception.getMessage(), exchange);
    }

    @ExceptionHandler({
            IllegalArgumentException.class,
            WebExchangeBindException.class,
            ConstraintViolationException.class
    })
    public ResponseEntity<ErrorResponse> handleBadRequest(
            Exception exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.BAD_REQUEST, "BAD_REQUEST", exception.getMessage(), exchange);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnknown(
            Exception exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", exception.getMessage(), exchange);
    }

    private static ResponseEntity<ErrorResponse> buildError(
            HttpStatus status,
            String error_code,
            String message,
            ServerWebExchange exchange
    ) {
        ErrorResponse response = new ErrorResponse(
                error_code,
                message,
                Instant.now(),
                exchange.getRequest().getPath().value()
        );
        return ResponseEntity.status(status).body(response);
    }
}
