ALTER TABLE parking_sessions
    ADD COLUMN base_price_snapshot DECIMAL(10, 2) NULL AFTER price_factor;

ALTER TABLE parking_sessions
    DROP CHECK chk_parking_sessions_state;

ALTER TABLE parking_sessions
    ADD CONSTRAINT chk_parking_sessions_state
        CHECK (
            (
                status = 'ENTERED'
                AND spot_id IS NULL
                AND base_price_snapshot IS NULL
                AND exit_time IS NULL
                AND amount IS NULL
            )
            OR (
                status = 'PARKED'
                AND spot_id IS NOT NULL
                AND base_price_snapshot IS NOT NULL
                AND exit_time IS NULL
                AND amount IS NULL
            )
            OR (
                status = 'EXITED'
                AND spot_id IS NOT NULL
                AND base_price_snapshot IS NOT NULL
                AND exit_time IS NOT NULL
                AND amount IS NOT NULL
            )
        );

CREATE TABLE processed_webhook_events
(
    event_id      CHAR(64)     NOT NULL,
    event_type    VARCHAR(20)  NOT NULL,
    license_plate VARCHAR(10)  NOT NULL,
    processed_at  TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_processed_webhook_events PRIMARY KEY (event_id),
    CONSTRAINT chk_processed_webhook_events_type
        CHECK (event_type IN ('ENTRY', 'PARKED', 'EXIT'))
);

CREATE INDEX idx_processed_webhook_events_plate
    ON processed_webhook_events (license_plate, processed_at);
