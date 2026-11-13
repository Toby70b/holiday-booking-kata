CREATE TABLE refunds (
    id                BIGSERIAL PRIMARY KEY,
    booking_id        BIGINT         NOT NULL REFERENCES bookings (id),
    booking_reference VARCHAR(20)    NOT NULL,
    amount            NUMERIC(10, 2) NOT NULL,
    reason            VARCHAR(500),
    status            VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    created_at        TIMESTAMP      NOT NULL DEFAULT now(),
    paid_at           TIMESTAMP,
    paid_by           VARCHAR(100)
);

CREATE INDEX idx_refunds_status ON refunds (status);
