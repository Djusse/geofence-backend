package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.ResolvedRecipient;
import com.yowyob.geofence.domain.model.RuleViolation;
import com.yowyob.geofence.domain.port.out.AlertPersistencePort;
import org.springframework.stereotype.Service;

/**
 * Creates and persists alerts raised by the evaluation agent.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Service
public class AlertService {

    private final AlertPersistencePort alerts;

    public AlertService(AlertPersistencePort alerts) {
        this.alerts = alerts;
    }

    public Alert raise(
            PlatformObject object,
            ObjectParameter parameter,
            ResolvedRecipient recipient,
            RuleViolation violation
    ) {
        // Les évaluateurs ne connaissent pas l'objet : ils laissent le marqueur {objet}.
        String object_label = object.name() != null ? "'" + object.name() + "'" : "inconnu";
        RuleViolation named_violation = new RuleViolation(
                violation.ruleType(),
                violation.severity(),
                violation.triggeringValue(),
                violation.message().replace("{objet}", object_label)
        );
        Alert alert = Alert.raise(
                object.id(),
                object.external_identifier(),
                parameter,
                recipient.platformId(),
                recipient.ownerUserId(),
                recipient.ownerType(),
                named_violation,
                object.external_user_id()
        );
        return alerts.save(alert);
    }
}
