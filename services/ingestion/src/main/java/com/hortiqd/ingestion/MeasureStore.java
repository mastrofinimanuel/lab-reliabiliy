package com.hortiqd.ingestion;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;

@Repository
public class MeasureStore {

    private final JdbcTemplate jdbc;

    public MeasureStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }
    
    @CircuitBreaker(name = "measureStore")
    @Retry(name = "measureStore")
    @Transactional
    public MeasureReceipt save(
            String deviceId,
            String areaId,
            String idempotencyKey,
            Instant measuredAt,
            BigDecimal value,
            String unit) {

        UUID newId = UUID.randomUUID();

        int inserted = jdbc.update("""
                INSERT INTO measures (
                    id, device_id, area_id, idempotency_key,
                    measured_at, measure_value, unit, received_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (device_id, idempotency_key) DO NOTHING
                """,
                newId,
                deviceId,
                areaId,
                idempotencyKey,
                Timestamp.from(measuredAt),
                value,
                unit,
                Timestamp.from(Instant.now()));

        if (inserted == 1) {
            return new MeasureReceipt(newId, false, "stored");
        }

        ExistingMeasure existing = jdbc.queryForObject("""
                SELECT id, area_id, measured_at, measure_value, unit
                FROM measures
                WHERE device_id = ? AND idempotency_key = ?
                """,
                (rs, rowNum) -> new ExistingMeasure(
                        rs.getObject("id", UUID.class),
                        rs.getString("area_id"),
                        rs.getTimestamp("measured_at").toInstant(),
                        rs.getBigDecimal("measure_value"),
                        rs.getString("unit")),
                deviceId,
                idempotencyKey);

        if (existing == null
                || !existing.areaId().equals(areaId)
                || !existing.measuredAt().equals(measuredAt)
                || existing.value().compareTo(value) != 0
                || !existing.unit().equals(unit)) {
            throw new IdempotencyConflictException(
                    "La Idempotency-Key è già stata usata per una misura diversa");
        }

        return new MeasureReceipt(existing.id(), true, "already-stored");
    }

    private record ExistingMeasure(
            UUID id,
            String areaId,
            Instant measuredAt,
            BigDecimal value,
            String unit) {
    }
}