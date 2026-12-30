package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.ParameterDetails;
import com.yowyob.geofence.domain.port.out.ParameterDetailsPersistencePort;
import com.yowyob.geofence.config.IngestionProperties;
import com.yowyob.geofence.config.MobileConfigProperties;
import com.yowyob.geofence.domain.exception.DeviceNotFoundException;
import com.yowyob.geofence.domain.exception.MobileConfigTokenExpiredException;
import com.yowyob.geofence.domain.exception.MobileConfigTokenNotFoundException;
import com.yowyob.geofence.domain.exception.MobileConfigUnavailableException;
import com.yowyob.geofence.domain.exception.PlatformObjectNotFoundException;
import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.MobileConfigToken;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.PossibleValue;
import com.yowyob.geofence.domain.model.StringParameter;
import com.yowyob.geofence.domain.port.in.ManageMobileConfigTokenUseCase;
import com.yowyob.geofence.domain.port.in.MobileConfigPayload;
import com.yowyob.geofence.domain.port.in.MobileConfigTokenIssued;
import com.yowyob.geofence.domain.port.out.DevicePersistencePort;
import com.yowyob.geofence.domain.port.out.MobileConfigTokenPersistencePort;
import com.yowyob.geofence.domain.port.out.NumericRulePersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import com.yowyob.geofence.domain.port.out.PossibleValuePersistencePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Application service implementing the mobile pairing token flow (L8).
 *
 * <p>Why tokens instead of an inline payload: a configuration carrying dozens of
 * parameters exceeds the density limit of a scannable QR code. The web console
 * used to fall back silently on a link-only QR, which lost both the parameter
 * mapping and the device-imposed transmission interval. The QR now carries a
 * short opaque URL; the mobile app exchanges it for the complete payload here.</p>
 *
 * <p>Security model, mirroring {@link AuthTokenService}: the raw token is drawn
 * from {@link SecureRandom}, base64url-encoded without padding and returned
 * exactly once. Only its SHA-256 hex digest is persisted, so a database leak
 * yields no usable pairing link. Tokens always expire, are bound to one object
 * and one device, and are revoked when the device API key is rotated.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-11-28
 */
@Service
public class MobileConfigTokenService implements ManageMobileConfigTokenUseCase {

    private static final Logger LOGGER = LoggerFactory.getLogger(MobileConfigTokenService.class);

    /** 32 bytes → 43 base64url characters: short enough for a QR, wide enough to be unguessable. */
    private static final int TOKEN_BYTES = 32;

    private final MobileConfigTokenPersistencePort token_persistence_port;
    private final PlatformObjectPersistencePort object_persistence_port;
    private final DevicePersistencePort device_persistence_port;
    private final ParameterPersistencePort parameter_persistence_port;
    private final PossibleValuePersistencePort possible_value_persistence_port;
    private final ParameterDetailsPersistencePort parameter_details_port;
    private final NumericRulePersistencePort numeric_rules_port;
    private final IngestionProperties ingestion_properties;
    private final MobileConfigProperties mobile_config_properties;
    private final SecureRandom secure_random = new SecureRandom();

    public MobileConfigTokenService(
            MobileConfigTokenPersistencePort token_persistence_port,
            PlatformObjectPersistencePort object_persistence_port,
            DevicePersistencePort device_persistence_port,
            ParameterPersistencePort parameter_persistence_port,
            PossibleValuePersistencePort possible_value_persistence_port,
            ParameterDetailsPersistencePort parameter_details_port,
            NumericRulePersistencePort numeric_rules_port,
            IngestionProperties ingestion_properties,
            MobileConfigProperties mobile_config_properties
    ) {
        this.token_persistence_port = token_persistence_port;
        this.object_persistence_port = object_persistence_port;
        this.device_persistence_port = device_persistence_port;
        this.parameter_persistence_port = parameter_persistence_port;
        this.possible_value_persistence_port = possible_value_persistence_port;
        this.parameter_details_port = parameter_details_port;
        this.numeric_rules_port = numeric_rules_port;
        this.ingestion_properties = ingestion_properties;
        this.mobile_config_properties = mobile_config_properties;
    }

    // ------------------------------------------------------------------
    // L8.3 — authenticated minting
    // ------------------------------------------------------------------

    @Override
    @Transactional
    public MobileConfigTokenIssued issueToken(
            UUID platform_id,
            UUID object_id,
            UUID device_id,
            Duration validity,
            UUID created_by
    ) {
        PlatformObject object = requireObjectOnPlatform(platform_id, object_id);
        Device device = requireDeviceOnObject(object_id, device_id);
        requirePairingCapableDevice(device);

        Duration effective_validity = validity == null
                ? Duration.ofDays(mobile_config_properties.getDefaultValidityDays())
                : MobileConfigToken.requireSupportedValidity(validity);

        // Bound the number of simultaneously usable links of a device: an operator
        // regenerating the QR repeatedly must not leave a trail of live links.
        pruneExcessTokens(device.id());

        String raw_token = generateRawToken();
        MobileConfigToken token = MobileConfigToken.create(
                object.id(), device.id(), hashToken(raw_token), created_by, effective_validity
        );
        MobileConfigToken saved = token_persistence_port.save(token);

        String config_url = mobile_config_properties.buildConfigUrl(raw_token);
        LOGGER.info(
                "Minted mobile config token {} for device {} (object {}), expires at {}",
                saved.id(), device.id(), object.id(), saved.expires_at()
        );

        return new MobileConfigTokenIssued(
                saved.id(),
                object.id(),
                device.id(),
                raw_token,
                config_url,
                saved.expires_at(),
                saved.created_at()
        );
    }

    // ------------------------------------------------------------------
    // L8.2 — public resolution
    // ------------------------------------------------------------------

    @Override
    @Transactional
    public MobileConfigPayload resolvePayload(String raw_token) {
        if (raw_token == null || raw_token.isBlank()) {
            throw new MobileConfigTokenNotFoundException("Lien de configuration introuvable.");
        }

        MobileConfigToken token = token_persistence_port.findByHash(hashToken(raw_token.trim()))
                .orElseThrow(() -> new MobileConfigTokenNotFoundException(
                        "Lien de configuration introuvable."
                ));

        if (token.isRevoked()) {
            throw new MobileConfigTokenExpiredException(
                    "Ce lien de configuration a été révoqué. Générez un nouveau QR code."
            );
        }
        if (token.isExpired()) {
            throw new MobileConfigTokenExpiredException(
                    "Ce lien de configuration a expiré. Générez un nouveau QR code."
            );
        }

        PlatformObject object = object_persistence_port.findById(token.object_id())
                .orElseThrow(() -> new MobileConfigTokenNotFoundException(
                        "Lien de configuration introuvable."
                ));
        Device device = device_persistence_port.findById(token.device_id())
                .orElseThrow(() -> new MobileConfigTokenNotFoundException(
                        "Lien de configuration introuvable."
                ));

        requirePairingCapableDevice(device);
        if (!object.isActive()) {
            throw new MobileConfigUnavailableException(
                    "L'objet surveillé est désactivé ; l'appairage est impossible pour le moment."
            );
        }
        if (!device.isActive()) {
            throw new MobileConfigUnavailableException(
                    "Le dispositif est désactivé ; l'appairage est impossible pour le moment."
            );
        }

        Map<String, Object> configuration = buildConfiguration(object, device);

        // Diagnostics only: the token stays usable after a reinstall.
        token.recordUse();
        token_persistence_port.save(token);

        return new MobileConfigPayload(
                object.id(),
                device.id(),
                device.type().wireValue(),
                object.name(),
                configuration,
                token.expires_at(),
                Instant.now()
        );
    }

    @Override
    @Transactional
    public void revokeAllForDevice(UUID device_id) {
        if (device_id == null) {
            return;
        }
        token_persistence_port.revokeAllByDeviceId(device_id);
        LOGGER.info("Revoked every mobile config token of device {}", device_id);
    }

    // ------------------------------------------------------------------
    // Payload assembly
    // ------------------------------------------------------------------

    /**
     * Rebuilds the {@code geofence-mobile-config} v1 payload from live rows.
     *
     * <p>Every parameter of the object is included, with its possible values for
     * STRING parameters, and the device-imposed transmission interval is always
     * present — the very two things the inline QR used to drop.</p>
     */
    private Map<String, Object> buildConfiguration(PlatformObject object, Device device) {
        List<ObjectParameter> parameters = parameter_persistence_port.findAllByObjectId(object.id());
        List<MobileQrConfigBuilder.ParameterSource> sources = new ArrayList<>(parameters.size());

        Map<UUID, ParameterDetails> details = parameter_details_port.findAll(parameters.stream().map(ObjectParameter::id).toList());
        for (ObjectParameter parameter : parameters) {
            ParameterDetails own = details.getOrDefault(parameter.id(), ParameterDetails.NONE);
            sources.add(new MobileQrConfigBuilder.ParameterSource(
                    parameter.id(),
                    parameter.name(),
                    parameter.parameter_type(),
                    own.sensorId(), // absent: alias heuristics on the name take over
                    resolveValeursPossibles(parameter),
                    own.unit(),
                    resolveLimites(parameter)
            ));
        }

        String ingestion_url = ingestion_properties.buildDeviceIngestionUrl(object.id(), device.api_key());

        return MobileQrConfigBuilder.build(
                object.id(),
                object.name(),
                ingestion_url,
                sources,
                device.type().wireValue(),
                device.transmission_interval_seconds()
        );
    }

    private AlertLimits resolveLimites(ObjectParameter parameter) {
        if (parameter.parameter_type() != ParameterType.NUMERIC) {
            return AlertLimits.NONE;
        }
        return AlertLimits.of(
                numeric_rules_port.findSimpleByParameterId(parameter.id()).orElse(null),
                numeric_rules_port.findDynamicByParameterId(parameter.id()).orElse(null)
        );
    }

    /** STRING parameters carry their allowed values in a side table. */
    private List<String> resolveValeursPossibles(ObjectParameter parameter) {
        if (!(parameter instanceof StringParameter) || parameter.parameter_type() != ParameterType.STRING) {
            return List.of();
        }
        List<PossibleValue> values = possible_value_persistence_port.findAllByStringParameterId(parameter.id());
        if (values.isEmpty()) {
            return List.of();
        }
        return values.stream()
                .map(PossibleValue::value)
                .toList();
    }

    // ------------------------------------------------------------------
    // Business guards
    // ------------------------------------------------------------------

    private PlatformObject requireObjectOnPlatform(UUID platform_id, UUID object_id) {
        PlatformObject object = object_persistence_port.findById(object_id)
                .orElseThrow(() -> new PlatformObjectNotFoundException("Object not found: " + object_id));
        if (platform_id != null && !platform_id.equals(object.platform_id())) {
            throw new PlatformObjectNotFoundException("Object not found: " + object_id);
        }
        return object;
    }

    private Device requireDeviceOnObject(UUID object_id, UUID device_id) {
        Device device = device_persistence_port.findById(device_id)
                .orElseThrow(() -> new DeviceNotFoundException("Device not found: " + device_id));
        if (!device.object_id().equals(object_id)) {
            throw new DeviceNotFoundException("Device " + device_id + " is not carried by object " + object_id);
        }
        return device;
    }

    /** Decision A8: a {@code hardware_sensor} is never paired with a QR code. */
    private void requirePairingCapableDevice(Device device) {
        if (!device.supportsQrCode()) {
            throw new MobileConfigUnavailableException(
                    "Le dispositif de type '" + device.type().wireValue()
                            + "' ne s'appaire pas par QR code. Utilisez le provisionnement matériel."
            );
        }
    }

    /**
     * Keeps at most {@code maxActiveTokensPerDevice} usable tokens per device by
     * revoking the oldest ones.
     */
    private void pruneExcessTokens(UUID device_id) {
        int max_active = Math.max(1, mobile_config_properties.getMaxActiveTokensPerDevice());
        List<MobileConfigToken> usable = token_persistence_port.findAllByDeviceId(device_id).stream()
                .filter(MobileConfigToken::isUsable)
                .sorted(Comparator.comparing(MobileConfigToken::created_at))
                .toList();

        int excess = usable.size() - (max_active - 1);
        for (int index = 0; index < excess; index++) {
            MobileConfigToken stale = usable.get(index);
            stale.revoke();
            token_persistence_port.save(stale);
        }
    }

    // ------------------------------------------------------------------
    // Token primitives (same recipe as AuthTokenService)
    // ------------------------------------------------------------------

    private String generateRawToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secure_random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hashToken(String raw_token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(raw_token.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte value : hash) {
                hex.append(String.format("%02x", value));
            }
            return hex.toString();
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to hash mobile config token.", exception);
        }
    }
}
