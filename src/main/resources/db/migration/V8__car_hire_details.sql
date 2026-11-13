CREATE TABLE car_hire_details (
    id                   BIGSERIAL PRIMARY KEY,
    booking_id           BIGINT      NOT NULL UNIQUE REFERENCES bookings (id),
    pickup_location_code VARCHAR(10) NOT NULL,
    return_location_code VARCHAR(10) NOT NULL,
    pickup_date          DATE        NOT NULL,
    return_date          DATE        NOT NULL,
    vehicle_group        VARCHAR(20) NOT NULL,
    driver_age           INTEGER     NOT NULL,
    young_driver         BOOLEAN     NOT NULL DEFAULT FALSE,
    daily_rate_pence     INTEGER     NOT NULL,
    supplier_rental_id   VARCHAR(50),
    created_at           TIMESTAMP   NOT NULL DEFAULT now()
);
