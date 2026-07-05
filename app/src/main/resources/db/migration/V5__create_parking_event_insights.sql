CREATE TABLE parking_event_insights
(
    event_id           CHAR(64)       NOT NULL,
    session_id         BIGINT         NOT NULL,
    event_type         VARCHAR(20)    NOT NULL,
    license_plate      VARCHAR(10)    NOT NULL,
    sector_id          VARCHAR(20)    NULL,
    spot_id            BIGINT         NULL,
    occurred_at        TIMESTAMP(3)   NOT NULL,
    processed_at       TIMESTAMP(3)   NOT NULL,
    entry_time         TIMESTAMP(3)   NOT NULL,
    duration_minutes   BIGINT         NULL,
    price_factor       DECIMAL(4, 2)  NOT NULL,
    base_price_snapshot DECIMAL(10, 2) NULL,
    amount             DECIMAL(10, 2) NULL,
    insight_version    SMALLINT       NOT NULL DEFAULT 1,
    CONSTRAINT pk_parking_event_insights PRIMARY KEY (event_id),
    CONSTRAINT chk_parking_event_insights_type
        CHECK (event_type IN ('ENTRY', 'PARKED', 'EXIT')),
    CONSTRAINT chk_parking_event_insights_duration
        CHECK (duration_minutes IS NULL OR duration_minutes >= 0),
    CONSTRAINT chk_parking_event_insights_amount
        CHECK (amount IS NULL OR amount >= 0)
);

CREATE INDEX idx_parking_insights_occurred
    ON parking_event_insights (occurred_at);

CREATE INDEX idx_parking_insights_type_occurred
    ON parking_event_insights (event_type, occurred_at);

CREATE INDEX idx_parking_insights_sector_occurred
    ON parking_event_insights (sector_id, occurred_at);

CREATE INDEX idx_parking_insights_session
    ON parking_event_insights (session_id, occurred_at);
