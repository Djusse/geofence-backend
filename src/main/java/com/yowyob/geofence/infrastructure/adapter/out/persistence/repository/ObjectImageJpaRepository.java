package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.ObjectImageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

public interface ObjectImageJpaRepository extends JpaRepository<ObjectImageEntity, UUID> {

    List<ObjectImageEntity> findByObjectIdOrderByPositionAsc(UUID objectId);

    long countByObjectId(UUID objectId);

    @Query("select coalesce(max(i.position), -1) from ObjectImageEntity i where i.objectId = :oid")
    int maxPositionByObjectId(@Param("oid") UUID objectId);

    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ObjectImageEntity i where i.objectId = :oid")
    void deleteByObjectId(@Param("oid") UUID objectId);
}
