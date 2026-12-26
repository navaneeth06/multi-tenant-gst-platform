CREATE TABLE outbox_events (
    id              UUID PRIMARY KEY     DEFAULT gen_random_uuid(),
    event_type      VARCHAR(30)  NOT NULL,
    aggregate_id    UUID         NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    attempts        INT          NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_error      VARCHAR(500),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at    TIMESTAMPTZ,

    CONSTRAINT chk_outbox_events_type CHECK (event_type IN ('INVOICE_CREATED')),
    CONSTRAINT chk_outbox_events_status CHECK (status IN ('PENDING', 'PROCESSED', 'FAILED'))
);

CREATE INDEX idx_outbox_events_pending ON outbox_events (next_attempt_at) WHERE status = 'PENDING';
