package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.AdminMagicLinkNonceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JPA repository for SuperAdmin magic-link nonces.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-30
 */
@Repository
public interface AdminMagicLinkNonceJpaRepository
        extends JpaRepository<AdminMagicLinkNonceEntity, String> {

    /**
     * Finds a nonce only if it is not revoked.
     */
    Optional<AdminMagicLinkNonceEntity> findByNonceAndRevokedFalse(String nonce);

    /**
     * Returns all active (non-revoked) nonces for a given user.
     */
    List<AdminMagicLinkNonceEntity> findAllByUserIdAndRevokedFalse(UUID userId);

    /**
     * Returns all active nonces regardless of user (used for global revocation).
     */
    List<AdminMagicLinkNonceEntity> findAllByRevokedFalse();

    /**
     * Bulk-revoke all non-revoked nonces for a given user.
     */
    @Modifying
    @Query("UPDATE AdminMagicLinkNonceEntity n SET n.revoked = true WHERE n.userId = :userId AND n.revoked = false")
    int revokeAllByUserId(@Param("userId") UUID userId);

    /**
     * Bulk-revoke all non-revoked nonces across all users.
     */
    @Modifying
    @Query("UPDATE AdminMagicLinkNonceEntity n SET n.revoked = true WHERE n.revoked = false")
    int revokeAll();
}
