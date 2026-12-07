CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL
);

CREATE TABLE shipments (
    id               BIGSERIAL PRIMARY KEY,
    tracking_number  VARCHAR(20)   NOT NULL UNIQUE,
    owner_id         BIGINT        NOT NULL REFERENCES users (id),
    recipient_name   VARCHAR(100)  NOT NULL,
    recipient_phone  VARCHAR(20)   NOT NULL,
    origin_city      VARCHAR(80)   NOT NULL,
    destination_city VARCHAR(80)   NOT NULL,
    weight_kg        NUMERIC(8, 2) NOT NULL,
    status           VARCHAR(30)   NOT NULL,
    created_at       TIMESTAMPTZ   NOT NULL,
    updated_at       TIMESTAMPTZ   NOT NULL,
    version          BIGINT        NOT NULL DEFAULT 0
);

CREATE INDEX idx_shipments_owner ON shipments (owner_id);
CREATE INDEX idx_shipments_status ON shipments (status);
CREATE INDEX idx_shipments_destination ON shipments (LOWER(destination_city));

CREATE TABLE tracking_events (
    id          BIGSERIAL PRIMARY KEY,
    shipment_id BIGINT       NOT NULL REFERENCES shipments (id) ON DELETE CASCADE,
    status      VARCHAR(30)  NOT NULL,
    location    VARCHAR(120) NOT NULL,
    note        VARCHAR(500),
    recorded_by VARCHAR(255) NOT NULL,
    occurred_at TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_tracking_events_shipment ON tracking_events (shipment_id);

CREATE TABLE audit_log (
    id          BIGSERIAL PRIMARY KEY,
    actor       VARCHAR(255) NOT NULL,
    action      VARCHAR(60)  NOT NULL,
    target      VARCHAR(255),
    occurred_at TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_audit_log_action ON audit_log (action);
