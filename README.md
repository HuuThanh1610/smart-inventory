# FastKho (Smart Inventory)

WMS modular monolith cho SME và shop online đa kênh tại Việt Nam (Shopee, TikTok Shop, Lazada, Facebook). Theo dõi tồn realtime theo kệ/lô, giữ hàng FEFO/FIFO, picking/pack/ship, hàng hoàn RMA, kiểm kê blind count, dashboard KPI và xuất Excel/CSV.

## Kiến trúc

- **Backend:** Spring Boot 3.4.4 / Java 21, PostgreSQL 16, Redis 7, Flyway, JWT + `X-Warehouse-Id`
- **Frontend:** React 18 / Vite / TypeScript / Ant Design / Zustand
- **Envelope:** `{ success, message, data, timestamp }`
- **Phân quyền kho:** SUPER_ADMIN mọi kho; manager/staff chỉ kho trong `user_warehouses`

## Tính năng

| Phase | Nội dung |
| --- | --- |
| 1 Foundation | Auth JWT, warehouse-scoped RBAC, master data kho / zone / location / SKU |
| 2 Inbound | PO → GRN → put-away |
| 3 Core storage | Tồn realtime, sổ cái, chuyển kệ / liên kho, cảnh báo hết hàng / hết hạn |
| 4 Outbound | Đơn xuất, allocate FEFO/FIFO, pick, scan-to-pack, vận đơn |
| 5 Returns & audit | RMA vào QUARANTINE, QC restock/write-off, kiểm kê blind count |
| 6 Dashboard & reports | KPI, nhập/xuất, kênh bán, dead stock, xuất Excel/CSV, Docker full stack |

## Chạy nhanh — Dev local

Giữ `docker-compose.yml` chỉ cho Postgres + Redis.

```bash
cp .env.example .env
docker compose up -d

cd backend
cp .env.example .env   # tùy chọn
mvn spring-boot:run    # http://localhost:8080

cd frontend
cp .env.example .env
npm install
npm run dev            # http://localhost:5173
```

Swagger UI: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) — Authorize bằng Bearer JWT.

## Chạy nhanh — Full Docker

Một lệnh cho Postgres, Redis, backend và frontend:

```bash
docker compose -f docker-compose.full.yml up --build -d
```

- UI: [http://localhost](http://localhost) (port `80`, đổi bằng `FRONTEND_PORT`)
- API: [http://localhost:8080](http://localhost:8080)
- Nginx proxy `/api/` sang backend

## Tài khoản demo

| Username | Password | Role | Kho |
| --- | --- | --- | --- |
| `admin` | `Admin@123` | SUPER_ADMIN | mọi kho |
| `manager_hcm` | `Manager@123` | WAREHOUSE_MANAGER | chỉ `WH-HCM` |

Kho mẫu: `WH-HCM`, `WH-HN`.

## API chính

| Method | Path | Ghi chú |
| --- | --- | --- |
| POST | `/api/v1/auth/login` | Access + refresh token |
| GET | `/api/v1/health` | Healthcheck Docker |
| CRUD | `/api/v1/warehouses`, `/zones`, `/locations`, `/products` | Master data |
| GET/POST | `/api/v1/purchase-orders`, `/goods-receipts`, `/putaway-tasks` | Inbound |
| GET | `/api/v1/inventory/stocks`, `/summary`, `/movements`, `/alerts` | Tồn & sổ cái |
| GET/POST | `/api/v1/transfers` | Bin-to-bin / liên kho |
| GET/POST | `/api/v1/sales-orders`, `/pick-lists`, `/pack-orders`, `/shipments` | Outbound |
| GET/POST | `/api/v1/returns`, `/cycle-counts` | RMA & kiểm kê |
| GET | `/api/v1/dashboard/overview` | KPI, kênh bán, dead stock (`days`, `deadStockDays`) |
| GET | `/api/v1/reports/inventory-stocks/export` | `format=xlsx\|csv` |
| GET | `/api/v1/reports/stock-movements/export` | `fromDate`, `toDate` |
| GET | `/api/v1/reports/dead-stock/export` | `days` |

Header `X-Warehouse-Id` bắt buộc cho ngữ cảnh kho. Sai kho → `403`.
