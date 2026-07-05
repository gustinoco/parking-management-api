CREATE TABLE sectors
(
    sector_id    VARCHAR(20)    NOT NULL,
    base_price   DECIMAL(10, 2) NOT NULL,
    max_capacity INT            NOT NULL,
    CONSTRAINT pk_sectors PRIMARY KEY (sector_id),
    CONSTRAINT chk_sectors_base_price CHECK (base_price >= 0),
    CONSTRAINT chk_sectors_max_capacity CHECK (max_capacity > 0)
);

CREATE TABLE parking_spots
(
    id        BIGINT      NOT NULL,
    sector_id VARCHAR(20) NOT NULL,
    latitude  DOUBLE      NOT NULL,
    longitude DOUBLE      NOT NULL,
    CONSTRAINT pk_parking_spots PRIMARY KEY (id),
    CONSTRAINT fk_parking_spots_sector
        FOREIGN KEY (sector_id) REFERENCES sectors (sector_id)
);

CREATE INDEX idx_parking_spots_sector ON parking_spots (sector_id);
