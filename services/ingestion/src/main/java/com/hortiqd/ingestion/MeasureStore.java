package com.hortiqd.ingestion;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
public class MeasureStore {

    private final MeasureRepository repository;

    public MeasureStore(MeasureRepository repository) {
        this.repository = repository;
    }

    public MeasureReceipt save(
            String deviceId,
            String areaId,
            String idempotencyKey,
            Instant measuredAt,
            BigDecimal value,
            String unit) {

        var existing = repository.findByDeviceIdAndIdempotencyKey(deviceId, idempotencyKey);
        if (existing.isPresent()) {
            return duplicateOrConflict(
                    existing.get(), areaId, measuredAt, value, unit);
        }

        UUID newId = UUID.randomUUID();
        MeasureEntity measure = new MeasureEntity(
                newId,
                deviceId,
                areaId,
                idempotencyKey,
                measuredAt,
                value,
                unit,
                Instant.now());

        try {
            repository.saveAndFlush(measure);
            return new MeasureReceipt(newId, false, "stored");
        } catch (DataIntegrityViolationException exception) {
            // Una richiesta concorrente può aver inserito la stessa chiave dopo il lookup.
            // La transazione di insert è già terminata/rollbackata: rileggiamo fuori da essa.
            var concurrent = repository.findByDeviceIdAndIdempotencyKey(deviceId, idempotencyKey);
            if (concurrent.isEmpty()) {
                throw exception;
            }
            return duplicateOrConflict(concurrent.get(), areaId, measuredAt, value, unit);
        }
    }

    private static MeasureReceipt duplicateOrConflict(
            MeasureEntity existing,
            String areaId,
            Instant measuredAt,
            BigDecimal value,
            String unit) {
        if (!existing.getAreaId().equals(areaId)
                || !existing.getMeasuredAt().equals(measuredAt)
                || existing.getValue().compareTo(value) != 0
                || !existing.getUnit().equals(unit)) {
            throw new IdempotencyConflictException(
                    "La Idempotency-Key è già stata usata per una misura diversa");
        }

        return new MeasureReceipt(existing.getId(), true, "already-stored");
    }
}
