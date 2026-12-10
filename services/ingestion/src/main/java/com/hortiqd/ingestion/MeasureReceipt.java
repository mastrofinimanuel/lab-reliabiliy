package com.hortiqd.ingestion;

import java.util.UUID;

public record MeasureReceipt(
        UUID id,
        boolean duplicate,
        String status) {
}