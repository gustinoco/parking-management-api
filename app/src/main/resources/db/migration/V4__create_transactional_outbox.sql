CREATE TABLE outbox_events
(
    sequence_id   BIGINT        NOT NULL AUTO_INCREMENT,
    event_id      CHAR(64)      NOT NULL,
    aggregate_key VARCHAR(64)   NOT NULL,
    event_type    VARCHAR(20)   NOT NULL,
    payload       JSON          NOT NULL,
    occurred_at   TIMESTAMP(3)  NOT NULL,
    published_at  TIMESTAMP(3)  NULL,
    attempts      INT           NOT NULL DEFAULT 0,
    last_error    VARCHAR(1000) NULL,
    CONSTRAINT pk_outbox_events PRIMARY KEY (sequence_id),
    CONSTRAINT uq_outbox_events_event_id UNIQUE (event_id),
    CONSTRAINT chk_outbox_events_type
        CHECK (event_type IN ('ENTRY', 'PARKED', 'EXIT')),
    CONSTRAINT chk_outbox_events_attempts CHECK (attempts >= 0)
);

CREATE INDEX idx_outbox_events_pending
    ON outbox_events (published_at, sequence_id);
