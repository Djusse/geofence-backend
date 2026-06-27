package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.PlatformObject;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Outbound port for reactive search of platform objects.
 *
 * <p>Implementations query a search engine (e.g. Elasticsearch) to provide
 * sub-millisecond full-text and filtered searches that relieve the SQL database
 * from expensive {@code LIKE} queries.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
public interface SearchPlatformObjectPort {

    /**
     * Full-text search on object name and description, scoped to a platform.
     *
     * @param platformId the platform to search within
     * @param query      free-text search string
     * @return a reactive stream of matching objects
     */
    Flux<PlatformObject> searchByText(UUID platformId, String query);

    /**
     * Filter objects by type, scoped to a platform.
     *
     * @param platformId the platform to filter within
     * @param objectType the object type code
     * @return a reactive stream of matching objects
     */
    Flux<PlatformObject> filterByType(UUID platformId, String objectType);

    /**
     * Indexes or re-indexes a single platform object document.
     *
     * @param object the domain object to index
     * @return a Mono completing when indexing is done
     */
    Mono<Void> index(PlatformObject object);

    /**
     * Removes a platform object document from the index.
     *
     * @param objectId the object identifier
     * @return a Mono completing when deletion is done
     */
    Mono<Void> removeFromIndex(UUID objectId);
}
