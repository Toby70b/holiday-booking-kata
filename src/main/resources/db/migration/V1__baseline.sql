CREATE TABLE customers (
    id               BIGSERIAL PRIMARY KEY,
    first_name       VARCHAR(100) NOT NULL,
    last_name        VARCHAR(100) NOT NULL,
    email            VARCHAR(255) NOT NULL UNIQUE,
    phone            VARCHAR(30),
    marketing_opt_in BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE TABLE hotels (
    id                  BIGSERIAL PRIMARY KEY,
    name                VARCHAR(200)   NOT NULL,
    city                VARCHAR(100)   NOT NULL,
    country             VARCHAR(2)     NOT NULL DEFAULT 'GB',
    supplier_hotel_code VARCHAR(50)    NOT NULL,
    nightly_rate        NUMERIC(10, 2) NOT NULL,
    max_guests          INTEGER        NOT NULL DEFAULT 4,
    active              BOOLEAN        NOT NULL DEFAULT TRUE
);

CREATE TABLE bookings (
    id                  BIGSERIAL PRIMARY KEY,
    booking_reference   VARCHAR(20)    NOT NULL UNIQUE,
    customer_id         BIGINT         NOT NULL REFERENCES customers (id),
    hotel_id            BIGINT         NOT NULL REFERENCES hotels (id),
    check_in_date       DATE           NOT NULL,
    check_out_date      DATE           NOT NULL,
    guests              INTEGER        NOT NULL,
    lead_guest_name     VARCHAR(200),
    status              VARCHAR(20)    NOT NULL,
    supplier_reference  VARCHAR(50),
    total_price         NUMERIC(10, 2) NOT NULL,
    currency            VARCHAR(3)     NOT NULL DEFAULT 'GBP',
    created_at          TIMESTAMP      NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP,
    cancelled_at        TIMESTAMP,
    cancellation_reason VARCHAR(500)
);

CREATE INDEX idx_bookings_customer ON bookings (customer_id);

CREATE TABLE booking_history (
    id         BIGSERIAL PRIMARY KEY,
    booking_id BIGINT      NOT NULL REFERENCES bookings (id),
    old_status VARCHAR(20),
    new_status VARCHAR(20) NOT NULL,
    changed_by VARCHAR(100),
    changed_at TIMESTAMP   NOT NULL DEFAULT now()
);
