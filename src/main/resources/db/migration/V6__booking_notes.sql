CREATE TABLE booking_notes (
    id         BIGSERIAL PRIMARY KEY,
    booking_id BIGINT        NOT NULL REFERENCES bookings (id),
    author     VARCHAR(100)  NOT NULL,
    note_text  VARCHAR(2000) NOT NULL,
    created_at TIMESTAMP     NOT NULL DEFAULT now()
);

ALTER TABLE booking_history ADD COLUMN note VARCHAR(500);
