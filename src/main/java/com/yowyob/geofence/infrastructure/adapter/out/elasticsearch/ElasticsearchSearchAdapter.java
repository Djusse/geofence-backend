package com.yowyob.geofence.infrastructure.adapter.out.elasticsearch;

import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.port.out.SearchPlatformObjectPort;
import com.yowyob.geofence.infrastructure.adapter.out.elasticsearch.document.PlatformObjectDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.elasticsearch.client.elc.ReactiveElasticsearchClient;
import org.springframework.data.elasticsearch.core.ReactiveElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.data.elasticsearch.core.query.StringQuery;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Elasticsearch adapter implementing {@link SearchPlatformObjectPort}.
 *
 * <p>Uses the reactive Spring Data Elasticsearch operations to perform
 * non-blocking full-text and filtered searches on the {@code geofence-objects}
 * index. Translates documents back to domain {@link PlatformObject} models.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
@Component
public class ElasticsearchSearchAdapter implements SearchPlatformObjectPort {

    private static final Logger log = LoggerFactory.getLogger(ElasticsearchSearchAdapter.class);

    private final ReactiveElasticsearchOperations esOps;

    public ElasticsearchSearchAdapter(ReactiveElasticsearchOperations esOps) {
        this.esOps = esOps;
    }

    @Override
    public Flux<PlatformObject> searchByText(UUID platformId, String query) {
        String esQuery = String.format("""
                {
                  "bool": {
                    "must": [
                      { "term":  { "platformId": "%s" } },
                      { "term":  { "active": true } },
                      { "multi_match": {
                          "query": "%s",
                          "fields": ["name^3", "description"],
                          "type": "best_fields",
                          "fuzziness": "AUTO"
                      }}
                    ]
                  }
                }
                """, platformId, query.replace("\"", "\\\""));

        return esOps.search(new StringQuery(esQuery), PlatformObjectDocument.class)
                .map(SearchHit::getContent)
                .map(this::toDomain)
                .doOnError(e -> log.error("ES searchByText error for platformId={}: {}", platformId, e.getMessage()));
    }

    @Override
    public Flux<PlatformObject> filterByType(UUID platformId, String objectType) {
        Criteria criteria = new Criteria("platformId").is(platformId.toString())
                .and(new Criteria("objectType").is(objectType))
                .and(new Criteria("active").is(true));

        return esOps.search(new CriteriaQuery(criteria), PlatformObjectDocument.class)
                .map(SearchHit::getContent)
                .map(this::toDomain)
                .doOnError(e -> log.error("ES filterByType error for platformId={}: {}", platformId, e.getMessage()));
    }

    @Override
    public Mono<Void> index(PlatformObject object) {
        PlatformObjectDocument doc = PlatformObjectDocument.fromDomain(object);
        return esOps.save(doc)
                .doOnSuccess(d -> log.debug("Indexed object {} in Elasticsearch", object.id()))
                .doOnError(e -> log.warn("Failed to index object {} in ES: {}", object.id(), e.getMessage()))
                .then();
    }

    @Override
    public Mono<Void> removeFromIndex(UUID objectId) {
        return esOps.delete(objectId.toString(), PlatformObjectDocument.class)
                .doOnSuccess(id -> log.debug("Removed object {} from Elasticsearch index", objectId))
                .doOnError(e -> log.warn("Failed to remove object {} from ES index: {}", objectId, e.getMessage()))
                .then();
    }

    // ─── Mapping ─────────────────────────────────────────────────────────────

    private PlatformObject toDomain(PlatformObjectDocument doc) {
        return new PlatformObject(
                UUID.fromString(doc.getId()),
                UUID.fromString(doc.getPlatformId()),
                doc.getName(),
                UUID.randomUUID(),           // external_identifier not stored in ES — placeholder
                doc.isActive(),
                doc.getCreatedAt() != null ? doc.getCreatedAt() : Instant.EPOCH,
                doc.getUpdatedAt() != null ? doc.getUpdatedAt() : Instant.EPOCH,
                doc.getDescription(),
                doc.getObjectType(),
                doc.getExternalUserId()
        );
    }
}
