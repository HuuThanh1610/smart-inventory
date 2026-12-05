CREATE TABLE batches (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id        UUID         NOT NULL REFERENCES products (id),
    batch_number      VARCHAR(80)  NOT NULL,
    manufacture_date  DATE,
    expiry_date       DATE,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by        VARCHAR(80),
    updated_by        VARCHAR(80),
    deleted_at        TIMESTAMPTZ,
    CONSTRAINT uq_batches_product_number UNIQUE (product_id, batch_number)
);

CREATE TABLE inventory_stocks (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    warehouse_id        UUID           NOT NULL REFERENCES warehouses (id),
    location_id         UUID           NOT NULL REFERENCES locations (id),
    product_id          UUID           NOT NULL REFERENCES products (id),
    batch_id            UUID           REFERENCES batches (id),
    quantity_on_hand    NUMERIC(14, 3) NOT NULL DEFAULT 0,
    quantity_allocated  NUMERIC(14, 3) NOT NULL DEFAULT 0,
    quantity_available  NUMERIC(14, 3) NOT NULL DEFAULT 0,
    version             BIGINT         NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by          VARCHAR(80),
    updated_by          VARCHAR(80),
    deleted_at          TIMESTAMPTZ,
    CONSTRAINT chk_inventory_on_hand CHECK (quantity_on_hand >= 0),
    CONSTRAINT chk_inventory_allocated CHECK (quantity_allocated >= 0),
    CONSTRAINT chk_inventory_available CHECK (quantity_available >= 0)
);

CREATE UNIQUE INDEX uq_inventory_stocks_with_batch
    ON inventory_stocks (warehouse_id, location_id, product_id, batch_id)
    WHERE batch_id IS NOT NULL AND deleted_at IS NULL;

CREATE UNIQUE INDEX uq_inventory_stocks_without_batch
    ON inventory_stocks (warehouse_id, location_id, product_id)
    WHERE batch_id IS NULL AND deleted_at IS NULL;

CREATE INDEX idx_inventory_stocks_warehouse_product
    ON inventory_stocks (warehouse_id, product_id)
    WHERE deleted_at IS NULL;

CREATE INDEX idx_inventory_stocks_location
    ON inventory_stocks (location_id)
    WHERE deleted_at IS NULL;

CREATE TABLE stock_movements (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    warehouse_id       UUID           NOT NULL REFERENCES warehouses (id),
    product_id         UUID           NOT NULL REFERENCES products (id),
    batch_id           UUID           REFERENCES batches (id),
    from_location_id   UUID           REFERENCES locations (id),
    to_location_id     UUID           REFERENCES locations (id),
    quantity           NUMERIC(14, 3) NOT NULL,
    movement_type      VARCHAR(40)    NOT NULL,
    reference_type     VARCHAR(40)    NOT NULL,
    reference_id       UUID           NOT NULL,
    note               VARCHAR(500),
    created_by         VARCHAR(80),
    created_at         TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_stock_movements_qty CHECK (quantity > 0),
    CONSTRAINT chk_stock_movements_type CHECK (movement_type IN (
        'INBOUND_RECEIVE', 'PUTAWAY', 'TRANSFER', 'PICK', 'SHIP', 'RETURN', 'ADJUSTMENT'
    )),
    CONSTRAINT chk_stock_movements_ref CHECK (reference_type IN (
        'GRN', 'PUTAWAY_TASK', 'TRANSFER', 'PICK_TASK', 'SHIPMENT', 'RETURN', 'ADJUSTMENT'
    ))
);

CREATE INDEX idx_stock_movements_warehouse ON stock_movements (warehouse_id, created_at DESC);
CREATE INDEX idx_stock_movements_reference ON stock_movements (reference_type, reference_id);

CREATE TABLE purchase_orders (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    warehouse_id   UUID         NOT NULL REFERENCES warehouses (id),
    po_number      VARCHAR(40)  NOT NULL UNIQUE,
    supplier_name  VARCHAR(255) NOT NULL,
    expected_date  DATE,
    status         VARCHAR(30)  NOT NULL DEFAULT 'DRAFT',
    note           VARCHAR(500),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by     VARCHAR(80),
    updated_by     VARCHAR(80),
    deleted_at     TIMESTAMPTZ,
    CONSTRAINT chk_po_status CHECK (status IN (
        'DRAFT', 'CONFIRMED', 'PARTIALLY_RECEIVED', 'RECEIVED', 'CANCELLED'
    ))
);

CREATE INDEX idx_purchase_orders_warehouse_status
    ON purchase_orders (warehouse_id, status)
    WHERE deleted_at IS NULL;

CREATE TABLE purchase_order_items (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    purchase_order_id  UUID           NOT NULL REFERENCES purchase_orders (id),
    product_id         UUID           NOT NULL REFERENCES products (id),
    ordered_qty        NUMERIC(14, 3) NOT NULL,
    received_qty       NUMERIC(14, 3) NOT NULL DEFAULT 0,
    created_at         TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by         VARCHAR(80),
    updated_by         VARCHAR(80),
    deleted_at         TIMESTAMPTZ,
    CONSTRAINT chk_po_item_ordered CHECK (ordered_qty > 0),
    CONSTRAINT chk_po_item_received CHECK (received_qty >= 0)
);

CREATE INDEX idx_purchase_order_items_po ON purchase_order_items (purchase_order_id);

CREATE TABLE goods_receipts (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    warehouse_id           UUID         NOT NULL REFERENCES warehouses (id),
    purchase_order_id      UUID         NOT NULL REFERENCES purchase_orders (id),
    grn_number             VARCHAR(40)  NOT NULL UNIQUE,
    receiving_location_id  UUID         NOT NULL REFERENCES locations (id),
    received_by            VARCHAR(80),
    received_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    status                 VARCHAR(20)  NOT NULL DEFAULT 'COMPLETED',
    note                   VARCHAR(500),
    created_at             TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by             VARCHAR(80),
    updated_by             VARCHAR(80),
    deleted_at             TIMESTAMPTZ,
    CONSTRAINT chk_grn_status CHECK (status IN ('COMPLETED'))
);

CREATE INDEX idx_goods_receipts_warehouse ON goods_receipts (warehouse_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_goods_receipts_po ON goods_receipts (purchase_order_id);

CREATE TABLE goods_receipt_items (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    goods_receipt_id        UUID           NOT NULL REFERENCES goods_receipts (id),
    purchase_order_item_id  UUID           NOT NULL REFERENCES purchase_order_items (id),
    product_id              UUID           NOT NULL REFERENCES products (id),
    batch_id                UUID           REFERENCES batches (id),
    received_qty            NUMERIC(14, 3) NOT NULL,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by              VARCHAR(80),
    updated_by              VARCHAR(80),
    deleted_at              TIMESTAMPTZ,
    CONSTRAINT chk_grn_item_qty CHECK (received_qty > 0)
);

CREATE INDEX idx_goods_receipt_items_grn ON goods_receipt_items (goods_receipt_id);

CREATE TABLE putaway_tasks (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    warehouse_id            UUID           NOT NULL REFERENCES warehouses (id),
    goods_receipt_id        UUID           NOT NULL REFERENCES goods_receipts (id),
    product_id              UUID           NOT NULL REFERENCES products (id),
    batch_id                UUID           REFERENCES batches (id),
    from_location_id        UUID           NOT NULL REFERENCES locations (id),
    suggested_location_id   UUID           REFERENCES locations (id),
    actual_location_id      UUID           REFERENCES locations (id),
    quantity                NUMERIC(14, 3) NOT NULL,
    status                  VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    assigned_to             VARCHAR(80),
    completed_at            TIMESTAMPTZ,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by              VARCHAR(80),
    updated_by              VARCHAR(80),
    deleted_at              TIMESTAMPTZ,
    CONSTRAINT chk_putaway_qty CHECK (quantity > 0),
    CONSTRAINT chk_putaway_status CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX idx_putaway_tasks_warehouse_status
    ON putaway_tasks (warehouse_id, status)
    WHERE deleted_at IS NULL;
