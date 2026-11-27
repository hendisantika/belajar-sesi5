-- =====================================================================
-- Idempotency key (posting & reversal) dan audit trail
-- =====================================================================

CREATE TABLE idempotency_key
(
    idem_key        VARCHAR(100) PRIMARY KEY,
    operation       VARCHAR(50)  NOT NULL,
    request_hash    VARCHAR(64)  NOT NULL,
    response_status INTEGER,
    response_body   TEXT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    expires_at      TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_idempotency_key_expires ON idempotency_key (expires_at);

COMMENT ON TABLE idempotency_key IS 'Idempotency-Key dari client; unique constraint mencegah aksi ganda';

CREATE TABLE audit_event
(
    id          BIGSERIAL PRIMARY KEY,
    event_type  VARCHAR(50)  NOT NULL,
    entity_type VARCHAR(50)  NOT NULL,
    entity_id   BIGINT       NOT NULL,
    actor       VARCHAR(100) NOT NULL,
    detail      VARCHAR(500),
    occurred_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_event_entity ON audit_event (entity_type, entity_id);
