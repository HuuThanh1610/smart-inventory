# FastKho (Smart Inventory)

Hệ thống WMS đa kho (modular monolith) cho SME. Phase 1 Foundation: auth JWT, warehouse-scoped RBAC, master data. Phase 2 Inbound: PO → GRN → put-away. Phase 3: tồn kho realtime, sổ cái, chuyển kệ / liên kho, cảnh báo hết hàng / hết hạn. Phase 4 Outbound: đơn xuất, giữ hàng FEFO/FIFO, picking, scan-to-pack, vận đơn. Phase 5: hàng hoàn RMA và kiểm kê Blind Count.

## Chạy toàn bộ từ đầu

```bash
# 1. Hạ tầng
cp .env.example .env
docker compose up -d

# 2. Backend (http://localhost:8080)
cd backend
cp .env.example .env   # tùy chọn
mvn spring-boot:run

# 3. Frontend (http://localhost:5173)
cd frontend
cp .env.example .env
npm install
npm run dev
```

Swagger UI: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) — Authorize bằng Bearer JWT.

## Tài khoản seed

| Username | Password | Role | Kho |
| --- | --- | --- | --- |
| `admin` | `Admin@123` | SUPER_ADMIN | mọi kho |
| `manager_hcm` | `Manager@123` | WAREHOUSE_MANAGER | chỉ `WH-HCM` |

Kho mẫu: `WH-HCM`, `WH-HN`.

## API Phase 1

| Method | Path | Ghi chú |
| --- | --- | --- |
| POST | `/api/v1/auth/login` | Access + refresh token, user, `warehouseIds` |
| POST | `/api/v1/auth/refresh` | |
| GET | `/api/v1/auth/me` | |
| GET/POST | `/api/v1/warehouses` | Tạo/xóa: SUPER_ADMIN |
| GET/PUT/DELETE | `/api/v1/warehouses/{id}` | |
| CRUD | `/api/v1/warehouses/{warehouseId}/zones` | Scope theo kho |
| CRUD | `/api/v1/warehouses/{warehouseId}/locations` | `POST .../bulk` tạo Aisle-Rack-Shelf-Bin |
| CRUD | `/api/v1/products` | Lọc SKU / barcode / trackingType |
| GET/POST/PUT | `/api/v1/purchase-orders` | Confirm / cancel |
| GET/POST | `/api/v1/goods-receipts` | Header `Idempotency-Key` |
| GET / POST confirm | `/api/v1/putaway-tasks` | Header `Idempotency-Key` |
| GET | `/api/v1/inventory/stocks` | Tồn theo vị trí / lô |
| GET | `/api/v1/inventory/summary` | Tổng hợp theo SKU + cờ lowStock |
| GET | `/api/v1/inventory/movements` | Sổ cái `stock_movements` |
| GET | `/api/v1/inventory/alerts` | Low stock + expiring batches |
| GET/POST | `/api/v1/transfers` | Bin-to-bin, warehouse, ship, receive, cancel |
| GET/POST | `/api/v1/sales-orders` | Confirm/allocate FEFO-FIFO, cancel |
| GET / POST complete | `/api/v1/pick-lists` | Header `Idempotency-Key` |
| GET/POST | `/api/v1/pack-orders` | start, scan, complete |
| GET/POST | `/api/v1/shipments` | Header `Idempotency-Key` |
| GET/POST | `/api/v1/returns` | Receive + inspect, header `Idempotency-Key` |
| GET/POST | `/api/v1/cycle-counts` | Submit, approve, reject |

Header `X-Warehouse-Id` bắt buộc cho ngữ cảnh kho. SUPER_ADMIN vào mọi kho; manager/staff chỉ kho trong `user_warehouses`. Sai kho → `403`.

Mọi response: `{ success, message, data, timestamp }`.
