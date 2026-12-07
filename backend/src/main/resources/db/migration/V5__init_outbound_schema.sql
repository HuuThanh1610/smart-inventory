CREATE TABLE sales_orders (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    warehouse_id       UUID         NOT NULL REFERENCES warehouses (id),
    so_number          VARCHAR(40)  NOT NULL UNIQUE,
    channel            VARCHAR(20)  NOT NULL,
    customer_name      VARCHAR(255) NOT NULL,
    customer_phone     VARCHAR(40),
    shipping_address   VARCHAR(500),
    status             VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    note               VARCHAR(500),
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by         VARCHAR(80),
    updated_by         VARCHAR(80),
    deleted_at         TIMESTAMPTZ,
    CONSTRAINT chk_sales_orders_channel CHECK (channel IN (
        'MANUAL', 'SHOPEE', 'TIKTOK', 'LAZADA', 'FACEBOOK'
    )),
    CONSTRAINT chk_sales_orders_status CHECK (status IN (
        'DRAFT', 'ALLOCATED', 'PICKING', 'PICKED', 'PACKED', 'SHIPPED', 'CANCELLED'
    ))
);

CREATE INDEX idx_sales_orders_warehouse_status
    ON sales_orders (warehouse_id, status)
    WHERE deleted_at IS NULL;

CREATE INDEX idx_sales_orders_warehouse_created
    ON sales_orders (warehouse_id, created_at DESC)
    WHERE deleted_at IS NULL;

CREATE TABLE sales_order_items (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sales_order_id   UUID           NOT NULL REFERENCES sales_orders (id),
    product_id       UUID           NOT NULL REFERENCES products (id),
    ordered_qty      NUMERIC(14, 3) NOT NULL,
    allocated_qty    NUMERIC(14, 3) NOT NULL DEFAULT 0,
    picked_qty       NUMERIC(14, 3) NOT NULL DEFAULT 0,
    packed_qty       NUMERIC(14, 3) NOT NULL DEFAULT 0,
    created_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by       VARCHAR(80),
    updated_by       VARCHAR(80),
    deleted_at       TIMESTAMPTZ,
    CONSTRAINT chk_so_item_ordered CHECK (ordered_qty > 0),
    CONSTRAINT chk_so_item_allocated CHECK (allocated_qty >= 0),
    CONSTRAINT chk_so_item_picked CHECK (picked_qty >= 0),
    CONSTRAINT chk_so_item_packed CHECK (packed_qty >= 0)
);

CREATE INDEX idx_sales_order_items_so ON sales_order_items (sales_order_id);

CREATE TABLE pick_lists (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    warehouse_id     UUID         NOT NULL REFERENCES warehouses (id),
    pick_number      VARCHAR(40)  NOT NULL UNIQUE,
    sales_order_id   UUID         NOT NULL REFERENCES sales_orders (id),
    status           VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    assigned_to      VARCHAR(80),
    completed_at     TIMESTAMPTZ,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by       VARCHAR(80),
    updated_by       VARCHAR(80),
    deleted_at       TIMESTAMPTZ,
    CONSTRAINT uq_pick_lists_sales_order UNIQUE (sales_order_id),
    CONSTRAINT chk_pick_lists_status CHECK (status IN (
        'PENDING', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'
    ))
);

CREATE INDEX idx_pick_lists_warehouse_status
    ON pick_lists (warehouse_id, status)
    WHERE deleted_at IS NULL;

CREATE TABLE pick_tasks (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pick_list_id         UUID           NOT NULL REFERENCES pick_lists (id),
    sales_order_item_id  UUID           NOT NULL REFERENCES sales_order_items (id),
    product_id           UUID           NOT NULL REFERENCES products (id),
    batch_id             UUID           REFERENCES batches (id),
    from_location_id     UUID           NOT NULL REFERENCES locations (id),
    to_location_id       UUID           REFERENCES locations (id),
    required_qty         NUMERIC(14, 3) NOT NULL,
    picked_qty           NUMERIC(14, 3) NOT NULL DEFAULT 0,
    status               VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    created_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by           VARCHAR(80),
    updated_by           VARCHAR(80),
    deleted_at           TIMESTAMPTZ,
    CONSTRAINT chk_pick_tasks_required CHECK (required_qty > 0),
    CONSTRAINT chk_pick_tasks_picked CHECK (picked_qty >= 0),
    CONSTRAINT chk_pick_tasks_status CHECK (status IN ('PENDING', 'COMPLETED'))
);

CREATE INDEX idx_pick_tasks_pick_list ON pick_tasks (pick_list_id);

CREATE TABLE pack_orders (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    warehouse_id     UUID           NOT NULL REFERENCES warehouses (id),
    sales_order_id   UUID           NOT NULL REFERENCES sales_orders (id),
    pack_number      VARCHAR(40)    NOT NULL UNIQUE,
    packed_by        VARCHAR(80),
    packed_at        TIMESTAMPTZ,
    package_weight   NUMERIC(14, 3),
    status           VARCHAR(20)    NOT NULL DEFAULT 'IN_PROGRESS',
    created_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by       VARCHAR(80),
    updated_by       VARCHAR(80),
    deleted_at       TIMESTAMPTZ,
    CONSTRAINT uq_pack_orders_sales_order UNIQUE (sales_order_id),
    CONSTRAINT chk_pack_orders_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED'))
);

CREATE INDEX idx_pack_orders_warehouse_status
    ON pack_orders (warehouse_id, status)
    WHERE deleted_at IS NULL;

CREATE TABLE shipments (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    warehouse_id       UUID         NOT NULL REFERENCES warehouses (id),
    sales_order_id     UUID         NOT NULL REFERENCES sales_orders (id),
    pack_order_id      UUID         NOT NULL REFERENCES pack_orders (id),
    shipment_number    VARCHAR(40)  NOT NULL UNIQUE,
    carrier            VARCHAR(20)  NOT NULL,
    tracking_number    VARCHAR(80)  NOT NULL,
    shipped_by         VARCHAR(80),
    shipped_at         TIMESTAMPTZ,
    status             VARCHAR(20)  NOT NULL DEFAULT 'SHIPPED',
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by         VARCHAR(80),
    updated_by         VARCHAR(80),
    deleted_at         TIMESTAMPTZ,
    CONSTRAINT uq_shipments_sales_order UNIQUE (sales_order_id),
    CONSTRAINT chk_shipments_carrier CHECK (carrier IN (
        'GHN', 'GHTK', 'SPX', 'VIETTEL_POST', 'SELF'
    )),
    CONSTRAINT chk_shipments_status CHECK (status IN ('SHIPPED'))
);

CREATE INDEX idx_shipments_warehouse_created
    ON shipments (warehouse_id, created_at DESC)
    WHERE deleted_at IS NULL;

-- WH-HN packing dock so pick → pack has a destination bin.
INSERT INTO zones (id, warehouse_id, code, name, type, status, created_by, updated_by)
VALUES
    ('55555555-5555-5555-5555-555555555563', '44444444-4444-4444-4444-444444444444',
     'PCK', 'Packing Station', 'PACKING', 'ACTIVE', 'seed', 'seed');

INSERT INTO locations (id, zone_id, warehouse_id, code, aisle, rack, shelf, bin, max_capacity, status, created_by, updated_by)
VALUES
    ('66666666-6666-6666-6666-666666666674', '55555555-5555-5555-5555-555555555563',
     '44444444-4444-4444-4444-444444444444', 'PACK-01', '03', '01', '01', '01',
     200, 'AVAILABLE', 'seed', 'seed');
