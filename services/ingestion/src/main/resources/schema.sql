CREATE TABLE IF NOT EXISTS measures (
    id UUID PRIMARY KEY,
    device_id VARCHAR(100) NOT NULL,
    area_id VARCHAR(100) NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    measured_at TIMESTAMPTZ NOT NULL,
    measure_value NUMERIC(18, 6) NOT NULL,
    unit VARCHAR(32) NOT NULL,
    received_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_measures_device_idempotency
        UNIQUE (device_id, idempotency_key)
);