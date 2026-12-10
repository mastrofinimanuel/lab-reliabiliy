package com.hortiqd.ingestion;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;

@Service
public class MeasureService {

    private final MeasureStore store;

    public MeasureService(MeasureStore store) {
        this.store = store;
    }

    @CircuitBreaker(name = "measureStore")
    @Retry(name = "measureStore")
    public MeasureReceipt ingest(String idempotencyKey, MeasureRequest request) {
        String deviceId = required(request.deviceId(), "deviceId", 100);
        String areaId = required(request.areaId(), "areaId", 100);
        String unit = required(request.unit(), "unit", 32);
        String key = required(idempotencyKey, "Idempotency-Key", 128);

        if (request.measuredAt() == null) {
            throw new InvalidMeasureException("measuredAt è obbligatorio");
        }
        if (request.value() == null) {
            throw new InvalidMeasureException("value è obbligatorio");
        }
        if (request.value().scale() > 6) {
            throw new InvalidMeasureException("value ammette al massimo 6 cifre decimali");
        }

        // PostgreSQL salva TIMESTAMPTZ con precisione al microsecondo.
        Instant measuredAt = request.measuredAt().truncatedTo(ChronoUnit.MICROS);

        return store.save(
                deviceId,
                areaId,
                key,
                measuredAt,
                request.value(),
                unit);
    }

    private static String required(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new InvalidMeasureException(field + " è obbligatorio");
        }

        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new InvalidMeasureException(
                    field + " supera la lunghezza massima di " + maxLength);
        }
        return normalized;
    }

    public static class InvalidMeasureException extends RuntimeException {
        public InvalidMeasureException(String message) {
            super(message);
        }
    }
}
