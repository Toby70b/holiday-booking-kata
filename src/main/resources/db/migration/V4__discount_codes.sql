CREATE TABLE discount_codes (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(40)    NOT NULL UNIQUE,
    discount_type   VARCHAR(20)    NOT NULL,
    amount          NUMERIC(10, 2) NOT NULL,
    minimum_spend   NUMERIC(10, 2),
    valid_from      DATE           NOT NULL,
    valid_to        DATE           NOT NULL,
    max_redemptions INTEGER,
    times_redeemed  INTEGER        NOT NULL DEFAULT 0,
    active          BOOLEAN        NOT NULL DEFAULT TRUE,
    created_by      VARCHAR(100),
    created_at      TIMESTAMP      NOT NULL DEFAULT now()
);

CREATE TABLE discount_code_redemptions (
    id               BIGSERIAL PRIMARY KEY,
    discount_code_id BIGINT    NOT NULL REFERENCES discount_codes (id),
    customer_id      BIGINT    NOT NULL REFERENCES customers (id),
    booking_id       BIGINT    NOT NULL REFERENCES bookings (id),
    redeemed_at      TIMESTAMP NOT NULL DEFAULT now()
);

ALTER TABLE bookings ADD COLUMN discount_code VARCHAR(40);
ALTER TABLE bookings ADD COLUMN discount_amount NUMERIC(10, 2) NOT NULL DEFAULT 0;
ALTER TABLE bookings ADD COLUMN amount_paid NUMERIC(10, 2);
UPDATE bookings SET amount_paid = total_price;
