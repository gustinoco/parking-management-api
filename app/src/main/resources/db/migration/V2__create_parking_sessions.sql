CREATE TABLE parking_sessions
(
    id                   BIGINT         NOT NULL AUTO_INCREMENT,
    license_plate        VARCHAR(10)    NOT NULL,
    entry_time           TIMESTAMP(3)   NOT NULL,
    exit_time            TIMESTAMP(3)   NULL,
    spot_id              BIGINT         NULL,
    status               VARCHAR(20)    NOT NULL,
    price_factor         DECIMAL(4, 2)  NOT NULL,
    amount               DECIMAL(10, 2) NULL,
    active_license_plate VARCHAR(10)
        GENERATED ALWAYS AS (
            CASE
                WHEN status IN ('ENTERED', 'PARKED') THEN license_plate
                ELSE NULL
            END
        ) STORED,
    active_spot_id       BIGINT
        GENERATED ALWAYS AS (
            CASE
                WHEN status = 'PARKED' THEN spot_id
                ELSE NULL
            END
        ) STORED,
    CONSTRAINT pk_parking_sessions PRIMARY KEY (id),
    CONSTRAINT fk_parking_sessions_spot
        FOREIGN KEY (spot_id) REFERENCES parking_spots (id),
    CONSTRAINT uq_parking_sessions_active_plate UNIQUE (active_license_plate),
    CONSTRAINT uq_parking_sessions_active_spot UNIQUE (active_spot_id),
    CONSTRAINT chk_parking_sessions_status
        CHECK (status IN ('ENTERED', 'PARKED', 'EXITED')),
    CONSTRAINT chk_parking_sessions_price_factor
        CHECK (price_factor > 0),
    CONSTRAINT chk_parking_sessions_amount
        CHECK (amount IS NULL OR amount >= 0),
    CONSTRAINT chk_parking_sessions_exit_time
        CHECK (exit_time IS NULL OR exit_time >= entry_time),
    CONSTRAINT chk_parking_sessions_state
        CHECK (
            (status = 'ENTERED' AND spot_id IS NULL AND exit_time IS NULL AND amount IS NULL)
            OR (status = 'PARKED' AND spot_id IS NOT NULL AND exit_time IS NULL AND amount IS NULL)
            OR (status = 'EXITED' AND exit_time IS NOT NULL AND amount IS NOT NULL)
        )
);

CREATE INDEX idx_parking_sessions_status ON parking_sessions (status);
CREATE INDEX idx_parking_sessions_entry_time ON parking_sessions (entry_time);
CREATE INDEX idx_parking_sessions_spot ON parking_sessions (spot_id);
