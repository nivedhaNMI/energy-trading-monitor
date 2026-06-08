-- ============================================================
-- V1__init_schema.sql
-- Energy Trading Signal Monitor — initial schema
-- ============================================================

CREATE TABLE IF NOT EXISTS energy_prices (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    instrument     VARCHAR(50)  NOT NULL,
    price_eur_mwh  NUMERIC(10,4) NOT NULL,
    exchange       VARCHAR(30)  NOT NULL,
    volume_mwh     NUMERIC(12,2),
    recorded_at    TIMESTAMP    NOT NULL,
    created_at     TIMESTAMP    NOT NULL DEFAULT NOW(),

    -- Sanity checks: prices and volume must be positive
    CONSTRAINT chk_price_positive  CHECK (price_eur_mwh > 0),
    CONSTRAINT chk_volume_positive CHECK (volume_mwh IS NULL OR volume_mwh > 0)
);

-- Composite index for the most common query pattern: instrument + time range
CREATE INDEX idx_prices_instrument_recorded ON energy_prices (instrument, recorded_at DESC);
CREATE INDEX idx_prices_recorded_at         ON energy_prices (recorded_at DESC);

CREATE TABLE IF NOT EXISTS trading_signals (
    id                    UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    instrument            VARCHAR(50)  NOT NULL,
    signal_type           VARCHAR(20)  NOT NULL,
    confidence            VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM',
    trigger_price_eur_mwh NUMERIC(10,4) NOT NULL,
    threshold_eur_mwh     NUMERIC(10,4) NOT NULL,
    rationale             TEXT,
    acknowledged          BOOLEAN      NOT NULL DEFAULT FALSE,
    triggered_at          TIMESTAMP    NOT NULL,
    created_at            TIMESTAMP    NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_signal_type  CHECK (signal_type  IN ('BUY', 'SELL', 'ALERT')),
    CONSTRAINT chk_confidence   CHECK (confidence   IN ('LOW', 'MEDIUM', 'HIGH'))
);

CREATE INDEX idx_signals_instrument   ON trading_signals (instrument);
CREATE INDEX idx_signals_type         ON trading_signals (signal_type);
CREATE INDEX idx_signals_triggered_at ON trading_signals (triggered_at DESC);
CREATE INDEX idx_signals_acknowledged ON trading_signals (acknowledged) WHERE acknowledged = FALSE;

-- Partial index: fast lookup of open (unacknowledged) signals
-- This is a real production technique — index only the rows you query most
COMMENT ON INDEX idx_signals_acknowledged IS
    'Partial index on unacknowledged signals only — keeps this small and fast as signals are acknowledged';
