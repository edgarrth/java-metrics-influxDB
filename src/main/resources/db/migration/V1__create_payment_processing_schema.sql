CREATE TABLE IF NOT EXISTS merchants (
    merchant_id       VARCHAR(36) PRIMARY KEY,
    legal_name        VARCHAR(160) NOT NULL,
    mcc               VARCHAR(4) NOT NULL,
    country           VARCHAR(2) NOT NULL,
    active            BOOLEAN NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS payments (
    payment_id          UUID PRIMARY KEY,
    merchant_id         VARCHAR(36) NOT NULL REFERENCES merchants(merchant_id),
    external_reference  VARCHAR(80) NOT NULL,
    customer_id         VARCHAR(80),
    amount              NUMERIC(19, 2) NOT NULL,
    currency            VARCHAR(3) NOT NULL,
    payment_method      VARCHAR(30) NOT NULL,
    status              VARCHAR(30) NOT NULL,
    processor           VARCHAR(80) NOT NULL,
    processor_code      VARCHAR(40) NOT NULL,
    authorization_code  VARCHAR(30),
    risk_score          INT NOT NULL,
    decline_reason      VARCHAR(240),
    authorized_at       TIMESTAMPTZ,
    captured_at         TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL,
    updated_at          TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_payments_merchant_external_reference UNIQUE (merchant_id, external_reference),
    CONSTRAINT chk_payments_amount_positive CHECK (amount > 0),
    CONSTRAINT chk_payments_currency_iso CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT chk_payments_risk_score CHECK (risk_score BETWEEN 0 AND 100)
);

CREATE INDEX IF NOT EXISTS idx_payments_merchant_created_at ON payments (merchant_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_payments_status_created_at ON payments (status, created_at DESC);
