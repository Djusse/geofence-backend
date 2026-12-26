package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import com.yowyob.geofence.application.i18n.Messages;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Public subscription plan catalogue entry.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record PlanAbonnementV1(
        String id,
        String nom,
        String description,
        BigDecimal prix,
        String devise,
        String periodeFacturation,
        String typePlan,
        LimitesPlanV1 limites,
        List<String> fonctionnalites,
        boolean estActif,
        Boolean estRecommande,
        Instant createdAt,
        Instant updatedAt
) {

    /** Traduit les textes fournis par défaut ; ceux saisis par le superAdmin restent tels quels. */
    public PlanAbonnementV1 localized(Messages.Lang lang) {
        return new PlanAbonnementV1(id, Messages.translate(nom, lang), Messages.translate(description, lang),
                prix, devise, periodeFacturation, typePlan, limites,
                fonctionnalites == null ? null : fonctionnalites.stream()
                        .map(feature -> Messages.translate(feature, lang)).toList(),
                estActif, estRecommande, createdAt, updatedAt);
    }
}
