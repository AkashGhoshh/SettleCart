-- Baseline schema for SettleCart Identity & Wallets (before user_code existed).
-- Forward-only migration: never edit this file after it has been applied to any environment.

CREATE TABLE IF NOT EXISTS users (
    id            UUID         PRIMARY KEY,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    enabled       BOOLEAN      NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE IF NOT EXISTS wallets (
    id                UUID           PRIMARY KEY,
    user_id           UUID           NOT NULL,
    available_balance NUMERIC(19, 2) NOT NULL,
    pending_balance   NUMERIC(19, 2) NOT NULL,
    currency          VARCHAR(3)     NOT NULL,
    version           BIGINT,
    created_at        TIMESTAMPTZ    NOT NULL,
    updated_at        TIMESTAMPTZ    NOT NULL,
    CONSTRAINT uk_wallets_user_id UNIQUE (user_id),
    CONSTRAINT fk_wallets_user FOREIGN KEY (user_id) REFERENCES users (id)
);
