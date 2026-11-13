CREATE TABLE loyalty_accounts (
    id             BIGSERIAL PRIMARY KEY,
    email          VARCHAR(255) NOT NULL UNIQUE,
    points_balance INTEGER      NOT NULL DEFAULT 0,
    tier           VARCHAR(20)  NOT NULL DEFAULT 'STANDARD',
    enrolled_at    TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE TABLE loyalty_transactions (
    id                BIGSERIAL PRIMARY KEY,
    account_id        BIGINT      NOT NULL REFERENCES loyalty_accounts (id),
    booking_reference VARCHAR(20),
    transaction_type  VARCHAR(20) NOT NULL,
    points            INTEGER     NOT NULL,
    description       VARCHAR(255),
    created_by        VARCHAR(100),
    created_at        TIMESTAMP   NOT NULL DEFAULT now()
);

CREATE INDEX idx_loyalty_tx_account ON loyalty_transactions (account_id);

ALTER TABLE bookings ADD COLUMN points_redeemed INTEGER NOT NULL DEFAULT 0;
ALTER TABLE bookings ADD COLUMN points_earned INTEGER NOT NULL DEFAULT 0;
