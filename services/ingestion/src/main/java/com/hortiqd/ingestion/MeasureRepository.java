package com.hortiqd.ingestion;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

public interface MeasureRepository extends JpaRepository<MeasureEntity, UUID> {

    @Override
    @Transactional
    <S extends MeasureEntity> S saveAndFlush(S entity);

    Optional<MeasureEntity> findByDeviceIdAndIdempotencyKey(
            String deviceId,
            String idempotencyKey);
}
