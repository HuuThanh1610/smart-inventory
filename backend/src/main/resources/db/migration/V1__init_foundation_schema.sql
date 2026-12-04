CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE users (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    username        VARCHAR(80)  NOT NULL UNIQUE,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(255) NOT NULL,
    role            VARCHAR(40)  NOT NULL,
    is_active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(80),
    updated_by      VARCHAR(80),
    deleted_at      TIMESTAMPTZ,
    CONSTRAINT chk_users_role CHECK (role IN ('SUPER_ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_STAFF'))
);

CREATE TABLE warehouses (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code        VARCHAR(40)  NOT NULL UNIQUE,
    name        VARCHAR(255) NOT NULL,
    address     VARCHAR(500),
    status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by  VARCHAR(80),
    updated_by  VARCHAR(80),
    deleted_at  TIMESTAMPTZ,
    CONSTRAINT chk_warehouses_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE TABLE user_warehouses (
    user_id       UUID NOT NULL REFERENCES users (id),
    warehouse_id  UUID NOT NULL REFERENCES warehouses (id),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, warehouse_id)
);

CREATE TABLE zones (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    warehouse_id  UUID         NOT NULL REFERENCES warehouses (id),
    code          VARCHAR(40)  NOT NULL,
    name          VARCHAR(255) NOT NULL,
    type          VARCHAR(20)  NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by    VARCHAR(80),
    updated_by    VARCHAR(80),
    deleted_at    TIMESTAMPTZ,
    CONSTRAINT uq_zones_warehouse_code UNIQUE (warehouse_id, code),
    CONSTRAINT chk_zones_type CHECK (type IN ('RECEIVING', 'STORAGE', 'PACKING', 'SHIPPING', 'QUARANTINE')),
    CONSTRAINT chk_zones_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE TABLE locations (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    zone_id       UUID         NOT NULL REFERENCES zones (id),
    warehouse_id  UUID         NOT NULL REFERENCES warehouses (id),
    code          VARCHAR(80)  NOT NULL,
    aisle         VARCHAR(20),
    rack          VARCHAR(20),
    shelf         VARCHAR(20),
    bin           VARCHAR(20),
    max_capacity  NUMERIC(14, 3),
    status        VARCHAR(20)  NOT NULL DEFAULT 'AVAILABLE',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by    VARCHAR(80),
    updated_by    VARCHAR(80),
    deleted_at    TIMESTAMPTZ,
    CONSTRAINT uq_locations_warehouse_code UNIQUE (warehouse_id, code),
    CONSTRAINT chk_locations_status CHECK (status IN ('AVAILABLE', 'FULL', 'LOCKED'))
);

CREATE TABLE products (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sku              VARCHAR(80)  NOT NULL UNIQUE,
    barcode          VARCHAR(80)  NOT NULL UNIQUE,
    name             VARCHAR(255) NOT NULL,
    description      TEXT,
    unit_of_measure  VARCHAR(20)  NOT NULL DEFAULT 'PCS',
    tracking_type    VARCHAR(20)  NOT NULL DEFAULT 'NONE',
    min_stock_level  NUMERIC(14, 3) NOT NULL DEFAULT 0,
    status           VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by       VARCHAR(80),
    updated_by       VARCHAR(80),
    deleted_at       TIMESTAMPTZ,
    CONSTRAINT chk_products_tracking CHECK (tracking_type IN ('NONE', 'BATCH', 'SERIAL')),
    CONSTRAINT chk_products_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX idx_users_role ON users (role) WHERE deleted_at IS NULL;
CREATE INDEX idx_zones_warehouse ON zones (warehouse_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_locations_warehouse ON locations (warehouse_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_locations_zone ON locations (zone_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_products_name ON products (name) WHERE deleted_at IS NULL;
CREATE INDEX idx_user_warehouses_warehouse ON user_warehouses (warehouse_id);
