package com.hortiqd.ingestion;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "measures",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_measures_device_idempotency",
                columnNames = {"device_id", "idempotency_key"}))
public class MeasureEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "device_id", nullable = false, length = 100)
    private String deviceId;

    @Column(name = "area_id", nullable = false, length = 100)
    private String areaId;

    @Column(name = "idempotency_key", nullable = false, length = 128)
    private String idempotencyKey;

    @Column(name = "measured_at", nullable = false)
    private Instant measuredAt;

    @Column(name = "measure_value", nullable = false, precision = 18, scale = 6)
    private BigDecimal value;

    @Column(name = "unit", nullable = false, length = 32)
    private String unit;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    protected MeasureEntity() {
    }

    public MeasureEntity(
            UUID id,
            String deviceId,
            String areaId,
            String idempotencyKey,
            Instant measuredAt,
            BigDecimal value,
            String unit,
            Instant receivedAt) {
        this.id = id;
        this.deviceId = deviceId;
        this.areaId = areaId;
        this.idempotencyKey = idempotencyKey;
        this.measuredAt = measuredAt;
        this.value = value;
        this.unit = unit;
        this.receivedAt = receivedAt;
    }

    public UUID getId() {
        return id;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public String getAreaId() {
        return areaId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public Instant getMeasuredAt() {
        return measuredAt;
    }

    public BigDecimal getValue() {
        return value;
    }

    public String getUnit() {
        return unit;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }
}
