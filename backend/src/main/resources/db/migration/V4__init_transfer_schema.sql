CREATE TABLE stock_transfers (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    transfer_number     VARCHAR(40)  NOT NULL UNIQUE,
    transfer_type       VARCHAR(40)  NOT NULL,
    from_warehouse_id   UUID         NOT NULL REFERENCES warehouses (id),
    to_warehouse_id     UUID         NOT NULL REFERENCES warehouses (id),
    status              VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    note                VARCHAR(500),
    shipped_by          VARCHAR(80),
    shipped_at          TIMESTAMPTZ,
    received_by         VARCHAR(80),
    received_at         TIMESTAMPTZ,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by          VARCHAR(80),
    updated_by          VARCHAR(80),
    deleted_at          TIMESTAMPTZ,
    CONSTRAINT chk_stock_transfers_type CHECK (transfer_type IN (
        'BIN_TO_BIN', 'WAREHOUSE_TO_WAREHOUSE'
    )),
    CONSTRAINT chk_stock_transfers_status CHECK (status IN (
        'DRAFT', 'IN_TRANSIT', 'COMPLETED', 'CANCELLED'
    ))
);

CREATE INDEX idx_stock_transfers_from_warehouse
    ON stock_transfers (from_warehouse_id, created_at DESC)
    WHERE deleted_at IS NULL;

CREATE INDEX idx_stock_transfers_to_warehouse
    ON stock_transfers (to_warehouse_id, created_at DESC)
    WHERE deleted_at IS NULL;

CREATE INDEX idx_stock_transfers_status
    ON stock_transfers (status)
    WHERE deleted_at IS NULL;

CREATE TABLE stock_transfer_items (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    transfer_id        UUID           NOT NULL REFERENCES stock_transfers (id),
    product_id         UUID           NOT NULL REFERENCES products (id),
    batch_id           UUID           REFERENCES batches (id),
    from_location_id   UUID           NOT NULL REFERENCES locations (id),
    to_location_id     UUID           REFERENCES locations (id),
    quantity           NUMERIC(14, 3) NOT NULL,
    created_at         TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by         VARCHAR(80),
    updated_by         VARCHAR(80),
    deleted_at         TIMESTAMPTZ,
    CONSTRAINT chk_stock_transfer_item_qty CHECK (quantity > 0)
);

CREATE INDEX idx_stock_transfer_items_transfer ON stock_transfer_items (transfer_id);

CREATE INDEX IF NOT EXISTS idx_stock_movements_warehouse
    ON stock_movements (warehouse_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_batches_expiry_date
    ON batches (expiry_date);

-- WH-HN needs bins so warehouse-to-warehouse receive can land stock.
INSERT INTO zones (id, warehouse_id, code, name, type, status, created_by, updated_by)
VALUES
    ('55555555-5555-5555-5555-555555555561', '44444444-4444-4444-4444-444444444444',
     'RCV', 'Receiving Dock', 'RECEIVING', 'ACTIVE', 'seed', 'seed'),
    ('55555555-5555-5555-5555-555555555562', '44444444-4444-4444-4444-444444444444',
     'STG', 'Main Storage', 'STORAGE', 'ACTIVE', 'seed', 'seed');

INSERT INTO locations (id, zone_id, warehouse_id, code, aisle, rack, shelf, bin, max_capacity, status, created_by, updated_by)
VALUES
    ('66666666-6666-6666-6666-666666666671', '55555555-5555-5555-5555-555555555561',
     '44444444-4444-4444-4444-444444444444', 'A01-R01-S01-B01', '01', '01', '01', '01',
     500, 'AVAILABLE', 'seed', 'seed'),
    ('66666666-6666-6666-6666-666666666672', '55555555-5555-5555-5555-555555555562',
     '44444444-4444-4444-4444-444444444444', 'A02-R01-S01-B01', '02', '01', '01', '01',
     1200, 'AVAILABLE', 'seed', 'seed'),
    ('66666666-6666-6666-6666-666666666673', '55555555-5555-5555-5555-555555555562',
     '44444444-4444-4444-4444-444444444444', 'A02-R01-S01-B02', '02', '01', '01', '02',
     1200, 'AVAILABLE', 'seed', 'seed');
