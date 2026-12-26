package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.application.i18n.Messages;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.RequestLanguage;
import com.yowyob.geofence.domain.exception.AlertNotFoundException;
import com.yowyob.geofence.domain.exception.ParameterLimitExceededException;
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
import com.yowyob.geofence.domain.exception.DeviceAlreadyAssociatedException;
import com.yowyob.geofence.domain.exception.DeviceNotFoundException;
import com.yowyob.geofence.domain.exception.MobileConfigTokenExpiredException;
import com.yowyob.geofence.domain.exception.MobileConfigTokenNotFoundException;
import com.yowyob.geofence.domain.exception.MobileConfigUnavailableException;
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
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.V1ErrorResponse;
import jakarta.validation.ConstraintViolationException;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Centralized HTTP exception mapping.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@RestControllerAdvice
@Order(-1) // Ensure it takes precedence for V1 if needed, or handles all
public class GlobalExceptionHandler {

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<Object> handleUserAlreadyExists(
            UserAlreadyExistsException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "USER_ALREADY_EXISTS", exception.getMessage(), exchange);
    }

    @ExceptionHandler(com.yowyob.geofence.domain.exception.MaintenanceModeException.class)
    public ResponseEntity<Object> handleMaintenance(
            com.yowyob.geofence.domain.exception.MaintenanceModeException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.SERVICE_UNAVAILABLE, "MAINTENANCE", exception.getMessage(), exchange);
    }

    @ExceptionHandler(SuperAdminLimitExceededException.class)
    public ResponseEntity<Object> handleSuperAdminLimit(
            SuperAdminLimitExceededException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "SUPER_ADMIN_LIMIT_EXCEEDED", exception.getMessage(), exchange);
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<Object> handleUserNotFound(
            UserNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", exception.getMessage(), exchange);
    }

    @ExceptionHandler(SubscriptionNotFoundException.class)
    public ResponseEntity<Object> handleSubscriptionNotFound(
            SubscriptionNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "ACTIVE_SUBSCRIPTION_NOT_FOUND", exception.getMessage(), exchange);
    }

    @ExceptionHandler(PlatformLimitExceededException.class)
    public ResponseEntity<Object> handlePlatformLimitExceeded(
            PlatformLimitExceededException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "PLATFORM_LIMIT_EXCEEDED", exception.getMessage(), exchange);
    }

    @ExceptionHandler(PlatformAlreadyExistsException.class)
    public ResponseEntity<Object> handlePlatformAlreadyExists(
            PlatformAlreadyExistsException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "PLATFORM_ALREADY_EXISTS", exception.getMessage(), exchange);
    }

    @ExceptionHandler(com.yowyob.geofence.domain.exception.PlatformApiKeyNotFoundException.class)
    public ResponseEntity<Object> handleApiKeyNotFound(
            com.yowyob.geofence.domain.exception.PlatformApiKeyNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "API_KEY_NOT_FOUND", exception.getMessage(), exchange);
    }

    /**
     * Une valeur qui dépasse la taille d'une colonne (nom trop long, par exemple) est une erreur
     * de saisie du client, pas une panne serveur. Les autres violations d'intégrité restent des
     * conflits de données.
     */
    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleDataIntegrity(
            org.springframework.dao.DataIntegrityViolationException exception,
            ServerWebExchange exchange
    ) {
        String detail = String.valueOf(exception.getMostSpecificCause().getMessage());
        if (detail.contains("value too long")) {
            return buildError(HttpStatus.BAD_REQUEST, "VALUE_TOO_LONG",
                    "Une des valeurs fournies est trop longue.", exchange);
        }
        return buildError(HttpStatus.CONFLICT, "DATA_CONFLICT",
                "La requête entre en conflit avec des données existantes.", exchange);
    }

    @ExceptionHandler(PlatformNotFoundException.class)
    public ResponseEntity<Object> handlePlatformNotFound(
            PlatformNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "PLATFORM_NOT_FOUND", exception.getMessage(), exchange);
    }

    @ExceptionHandler(PlatformObjectLimitExceededException.class)
    public ResponseEntity<Object> handlePlatformObjectLimitExceeded(
            PlatformObjectLimitExceededException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "OBJECT_LIMIT_EXCEEDED", exception.getMessage(), exchange);
    }

    @ExceptionHandler(PlatformObjectAlreadyExistsException.class)
    public ResponseEntity<Object> handlePlatformObjectAlreadyExists(
            PlatformObjectAlreadyExistsException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "OBJECT_ALREADY_EXISTS", exception.getMessage(), exchange);
    }

    @ExceptionHandler(PlatformObjectNotFoundException.class)
    public ResponseEntity<Object> handlePlatformObjectNotFound(
            PlatformObjectNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "OBJECT_NOT_FOUND", exception.getMessage(), exchange);
    }

    @ExceptionHandler(DeviceNotFoundException.class)
    public ResponseEntity<Object> handleDeviceNotFound(
            DeviceNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "DEVICE_NOT_FOUND", exception.getMessage(), exchange);
    }

    /**
     * L8 : unknown pairing token. The message stays deliberately vague because
     * the endpoint is public — it must not confirm which tokens ever existed.
     */
    @ExceptionHandler(MobileConfigTokenNotFoundException.class)
    public ResponseEntity<Object> handleMobileConfigTokenNotFound(
            MobileConfigTokenNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "MOBILE_CONFIG_TOKEN_NOT_FOUND", exception.getMessage(), exchange);
    }

    /**
     * L8 : the token exists but is expired or revoked. {@code 410 Gone} tells the
     * mobile app to ask for a fresh QR instead of retrying the same URL.
     */
    @ExceptionHandler(MobileConfigTokenExpiredException.class)
    public ResponseEntity<Object> handleMobileConfigTokenExpired(
            MobileConfigTokenExpiredException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.GONE, "MOBILE_CONFIG_TOKEN_EXPIRED", exception.getMessage(), exchange);
    }

    /** L8 : the token is fine but the device can no longer be paired right now. */
    @ExceptionHandler(MobileConfigUnavailableException.class)
    public ResponseEntity<Object> handleMobileConfigUnavailable(
            MobileConfigUnavailableException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "MOBILE_CONFIG_UNAVAILABLE", exception.getMessage(), exchange);
    }

    /**
     * Un objet ne porte qu'un seul et unique dispositif (decision A6). Tenter d'en
     * enregistrer un second est une violation de regle metier : 409 et non 500.
     */
    @ExceptionHandler(DeviceAlreadyAssociatedException.class)
    public ResponseEntity<Object> handleDeviceAlreadyAssociated(
            DeviceAlreadyAssociatedException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "DEVICE_ALREADY_ASSOCIATED", exception.getMessage(), exchange);
    }

    @ExceptionHandler(com.yowyob.geofence.domain.exception.DeviceManagerException.class)
    public ResponseEntity<Object> handleDeviceManager(
            com.yowyob.geofence.domain.exception.DeviceManagerException exception,
            ServerWebExchange exchange
    ) {
        HttpStatus status = switch (exception.kind()) {
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
        };
        return buildError(status, exception.code(), exception.getMessage(), exchange);
    }

    @ExceptionHandler(ParameterNotFoundException.class)
    public ResponseEntity<Object> handleParameterNotFound(
            ParameterNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "PARAMETER_NOT_FOUND", exception.getMessage(), exchange);
    }

    @ExceptionHandler({InactivePlatformException.class, InactivePlatformObjectException.class})
    public ResponseEntity<Object> handleInactiveResource(
            RuntimeException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "INACTIVE_RESOURCE", exception.getMessage(), exchange);
    }

    /**
     * Quota de parametres atteint pour un objet : violation de regle metier,
     * donc 409 et non 500. Le client peut ainsi afficher un message d'upgrade
     * d'abonnement au lieu d'une erreur serveur generique.
     */
    @ExceptionHandler(ParameterLimitExceededException.class)
    public ResponseEntity<Object> handleParameterLimitExceeded(
            ParameterLimitExceededException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "PARAMETER_LIMIT_EXCEEDED", exception.getMessage(), exchange);
    }

    @ExceptionHandler(AlertNotFoundException.class)
    public ResponseEntity<Object> handleAlertNotFound(
            AlertNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "ALERT_NOT_FOUND", exception.getMessage(), exchange);
    }

    @ExceptionHandler(RuleNotFoundException.class)
    public ResponseEntity<Object> handleRuleNotFound(
            RuleNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "RULE_NOT_FOUND", exception.getMessage(), exchange);
    }

    @ExceptionHandler(RuleTypeConflictException.class)
    public ResponseEntity<Object> handleRuleTypeConflict(
            RuleTypeConflictException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "RULE_TYPE_ALREADY_CONFIGURED", exception.getMessage(), exchange);
    }

    @ExceptionHandler(DuplicatePossibleValueException.class)
    public ResponseEntity<Object> handleDuplicatePossibleValue(
            DuplicatePossibleValueException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "POSSIBLE_VALUE_ALREADY_EXISTS", exception.getMessage(), exchange);
    }

    @ExceptionHandler(ParameterTypeMismatchException.class)
    public ResponseEntity<Object> handleParameterTypeMismatch(
            ParameterTypeMismatchException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.BAD_REQUEST, "PARAMETER_TYPE_MISMATCH", exception.getMessage(), exchange);
    }

    @ExceptionHandler(InvalidRuleConfigurationException.class)
    public ResponseEntity<Object> handleInvalidRuleConfiguration(
            InvalidRuleConfigurationException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.BAD_REQUEST, "INVALID_RULE_CONFIGURATION", exception.getMessage(), exchange);
    }

    @ExceptionHandler(ObjectImageNotFoundException.class)
    public ResponseEntity<Object> handleObjectImageNotFound(
            ObjectImageNotFoundException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.NOT_FOUND, "IMAGE_NOT_FOUND", exception.getMessage(), exchange);
    }

    @ExceptionHandler(ImageLimitExceededException.class)
    public ResponseEntity<Object> handleImageLimitExceeded(
            ImageLimitExceededException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.CONFLICT, "IMAGE_LIMIT_EXCEEDED", exception.getMessage(), exchange);
    }

    @ExceptionHandler(UnsupportedImageTypeException.class)
    public ResponseEntity<Object> handleUnsupportedImageType(
            UnsupportedImageTypeException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_IMAGE_TYPE", exception.getMessage(), exchange);
    }

    @ExceptionHandler(ImageTooLargeException.class)
    public ResponseEntity<Object> handleImageTooLarge(
            ImageTooLargeException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.valueOf(413), "IMAGE_TOO_LARGE", exception.getMessage(), exchange);
    }

    @ExceptionHandler({InvalidCredentialsException.class, InactiveAccountException.class, SuspendedAccountException.class})
    public ResponseEntity<Object> handleUnauthorized(
            RuntimeException exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_ERROR", exception.getMessage(), exchange);
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public ResponseEntity<Object> handleBindException(
            WebExchangeBindException exception,
            ServerWebExchange exchange
    ) {
        Map<String, List<String>> details = exception.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.groupingBy(
                        FieldError::getField,
                        Collectors.mapping(FieldError::getDefaultMessage, Collectors.toList())
                ));
        return buildError(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Erreur de validation", details, exchange);
    }

    @ExceptionHandler({
            IllegalArgumentException.class,
            ConstraintViolationException.class,
            java.time.format.DateTimeParseException.class
    })
    public ResponseEntity<Object> handleBadRequest(
            Exception exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.BAD_REQUEST, "BAD_REQUEST", exception.getMessage(), exchange);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Object> handleResponseStatus(
            ResponseStatusException exception,
            ServerWebExchange exchange
    ) {
        HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
        return buildError(status, status.name(), exception.getReason() == null ? status.getReasonPhrase() : exception.getReason(), exchange);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnknown(
            Exception exception,
            ServerWebExchange exchange
    ) {
        return buildError(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", exception.getMessage(), exchange);
    }

    private static ResponseEntity<Object> buildError(
            HttpStatus status,
            String error_code,
            String message,
            ServerWebExchange exchange
    ) {
        return buildError(status, error_code, message, null, exchange);
    }

    private static ResponseEntity<Object> buildError(
            HttpStatus status,
            String error_code,
            String message,
            Map<String, List<String>> details,
            ServerWebExchange exchange
    ) {
        String path = exchange.getRequest().getPath().value();
        Messages.Lang lang = RequestLanguage.of(exchange);
        message = Messages.translate(message, lang);
        if (details != null) {
            details.replaceAll((field, errors) -> errors.stream().map(error -> Messages.translate(error, lang)).toList());
        }

        if (path.startsWith("/v1")) {
            V1ErrorResponse response = new V1ErrorResponse(
                    message,
                    error_code,
                    status.value(),
                    details != null ? details : new HashMap<>()
            );
            return ResponseEntity.status(status).body(response);
        }

        ErrorResponse response = new ErrorResponse(
                error_code,
                message,
                Instant.now(),
                path
        );
        return ResponseEntity.status(status).body(response);
    }
}
