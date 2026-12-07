CREATE TABLE return_orders (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    warehouse_id             UUID         NOT NULL REFERENCES warehouses (id),
    rma_number               VARCHAR(40)  NOT NULL UNIQUE,
    sales_order_id           UUID         REFERENCES sales_orders (id),
    reason                   VARCHAR(40)  NOT NULL,
    quarantine_location_id   UUID         NOT NULL REFERENCES locations (id),
    status                   VARCHAR(20)  NOT NULL DEFAULT 'RECEIVED',
    received_by              VARCHAR(80),
    received_at              TIMESTAMPTZ,
    inspected_by             VARCHAR(80),
    inspected_at             TIMESTAMPTZ,
    note                     VARCHAR(500),
    created_at               TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by               VARCHAR(80),
    updated_by               VARCHAR(80),
    deleted_at               TIMESTAMPTZ,
    CONSTRAINT chk_return_orders_reason CHECK (reason IN (
        'COD_REFUSED', 'DAMAGED', 'WRONG_ITEM', 'CUSTOMER_CHANGE_MIND', 'OTHER'
    )),
    CONSTRAINT chk_return_orders_status CHECK (status IN (
        'RECEIVED', 'COMPLETED', 'CANCELLED'
    ))
);

CREATE INDEX idx_return_orders_warehouse_status
    ON return_orders (warehouse_id, status)
    WHERE deleted_at IS NULL;

CREATE INDEX idx_return_orders_warehouse_created
    ON return_orders (warehouse_id, created_at DESC)
    WHERE deleted_at IS NULL;

CREATE TABLE return_order_items (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    return_order_id      UUID           NOT NULL REFERENCES return_orders (id),
    product_id           UUID           NOT NULL REFERENCES products (id),
    batch_id             UUID           REFERENCES batches (id),
    returned_qty         NUMERIC(14, 3) NOT NULL,
    good_qty             NUMERIC(14, 3) NOT NULL DEFAULT 0,
    damaged_qty          NUMERIC(14, 3) NOT NULL DEFAULT 0,
    restock_location_id  UUID           REFERENCES locations (id),
    disposition          VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    created_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by           VARCHAR(80),
    updated_by           VARCHAR(80),
    deleted_at           TIMESTAMPTZ,
    CONSTRAINT chk_return_item_returned CHECK (returned_qty > 0),
    CONSTRAINT chk_return_item_good CHECK (good_qty >= 0),
    CONSTRAINT chk_return_item_damaged CHECK (damaged_qty >= 0),
    CONSTRAINT chk_return_item_disposition CHECK (disposition IN (
        'PENDING', 'RESTOCKED', 'WRITTEN_OFF', 'PARTIAL'
    ))
);

CREATE INDEX idx_return_order_items_rma ON return_order_items (return_order_id);

CREATE TABLE cycle_count_sessions (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    warehouse_id     UUID         NOT NULL REFERENCES warehouses (id),
    session_number   VARCHAR(40)  NOT NULL UNIQUE,
    zone_id          UUID         REFERENCES zones (id),
    blind_count      BOOLEAN      NOT NULL DEFAULT TRUE,
    status           VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
    assigned_to      VARCHAR(80),
    approved_by      VARCHAR(80),
    approved_at      TIMESTAMPTZ,
    note             VARCHAR(500),
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by       VARCHAR(80),
    updated_by       VARCHAR(80),
    deleted_at       TIMESTAMPTZ,
    CONSTRAINT chk_cycle_count_status CHECK (status IN (
        'OPEN', 'PENDING_APPROVAL', 'APPROVED', 'REJECTED', 'CANCELLED'
    ))
);

CREATE INDEX idx_cycle_count_sessions_warehouse_status
    ON cycle_count_sessions (warehouse_id, status)
    WHERE deleted_at IS NULL;

CREATE TABLE cycle_count_items (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    session_id    UUID           NOT NULL REFERENCES cycle_count_sessions (id),
    location_id   UUID           NOT NULL REFERENCES locations (id),
    product_id    UUID           NOT NULL REFERENCES products (id),
    batch_id      UUID           REFERENCES batches (id),
    system_qty    NUMERIC(14, 3) NOT NULL,
    counted_qty   NUMERIC(14, 3),
    variance_qty  NUMERIC(14, 3),
    note          VARCHAR(500),
    created_at    TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by    VARCHAR(80),
    updated_by    VARCHAR(80),
    deleted_at    TIMESTAMPTZ,
    CONSTRAINT chk_cycle_count_item_system CHECK (system_qty >= 0)
);

CREATE INDEX idx_cycle_count_items_session ON cycle_count_items (session_id);

INSERT INTO zones (id, warehouse_id, code, name, type, status, created_by, updated_by)
VALUES
    ('55555555-5555-5555-5555-555555555555', '33333333-3333-3333-3333-333333333333',
     'QRN', 'Quarantine Hold', 'QUARANTINE', 'ACTIVE', 'seed', 'seed'),
    ('55555555-5555-5555-5555-555555555564', '44444444-4444-4444-4444-444444444444',
     'QRN', 'Quarantine Hold', 'QUARANTINE', 'ACTIVE', 'seed', 'seed');

INSERT INTO locations (id, zone_id, warehouse_id, code, aisle, rack, shelf, bin, max_capacity, status, created_by, updated_by)
VALUES
    ('66666666-6666-6666-6666-666666666666', '55555555-5555-5555-5555-555555555555',
     '33333333-3333-3333-3333-333333333333', 'QUAR-01', '05', '01', '01', '01',
     200, 'AVAILABLE', 'seed', 'seed'),
    ('66666666-6666-6666-6666-666666666675', '55555555-5555-5555-5555-555555555564',
     '44444444-4444-4444-4444-444444444444', 'QUAR-01', '05', '01', '01', '01',
     200, 'AVAILABLE', 'seed', 'seed');
