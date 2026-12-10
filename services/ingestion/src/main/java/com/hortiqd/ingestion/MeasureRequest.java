package com.hortiqd.ingestion;

import java.math.BigDecimal;
import java.time.Instant;

public record MeasureRequest(
        String deviceId,
        String areaId,
        Instant measuredAt,
        BigDecimal value,
        String unit) {
}