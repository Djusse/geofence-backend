package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.ScheduledReport;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.ScheduledReportEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper between {@link ScheduledReport} and its JPA entity.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class ScheduledReportPersistenceMapper {

    public ScheduledReport toDomain(ScheduledReportEntity entity) {
        return new ScheduledReport(
                entity.getId(),
                entity.getUserId(),
                entity.getTitre(),
                entity.getPortee(),
                entity.getFrequence(),
                entity.getFormat(),
                entity.getEmailDestinataire(),
                entity.isEstActif(),
                entity.getProchainEnvoiAt(),
                entity.getCreatedAt()
        );
    }

    public ScheduledReportEntity toEntity(ScheduledReport domain) {
        return new ScheduledReportEntity(
                domain.id(),
                domain.userId(),
                domain.titre(),
                domain.portee(),
                domain.frequence(),
                domain.format(),
                domain.emailDestinataire(),
                domain.estActif(),
                domain.prochainEnvoiAt(),
                domain.createdAt()
        );
    }
}
