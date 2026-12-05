-- Seed users. Password hashes are BCrypt (cost 10):
--   admin / Admin@123
--   manager_hcm / Manager@123
INSERT INTO users (id, username, email, password_hash, full_name, role, is_active, created_by, updated_by)
VALUES
    ('11111111-1111-1111-1111-111111111111',
     'admin',
     'admin@smart-inventory.local',
     '$2b$10$zTCvcdOlm5wvHVkh.rCWR.gdPxGE7T0H/1IpxCoSbToFNDUjbdkTe',
     'System Super Admin',
     'SUPER_ADMIN',
     TRUE,
     'seed',
     'seed'),
    ('22222222-2222-2222-2222-222222222222',
     'manager_hcm',
     'manager.hcm@smart-inventory.local',
     '$2b$10$UoQ91tfyor/AS5tHOsSamu0.AyqFfAG.6VkQo.PQ2hRVtGKnowhGa',
     'HCM Warehouse Manager',
     'WAREHOUSE_MANAGER',
     TRUE,
     'seed',
     'seed');

INSERT INTO warehouses (id, code, name, address, status, created_by, updated_by)
VALUES
    ('33333333-3333-3333-3333-333333333333',
     'WH-HCM',
     'Kho Hồ Chí Minh',
     '12 Nguyễn Văn Linh, Quận 7, TP. Hồ Chí Minh',
     'ACTIVE',
     'seed',
     'seed'),
    ('44444444-4444-4444-4444-444444444444',
     'WH-HN',
     'Kho Hà Nội',
     '88 Phạm Văn Đồng, Cầu Giấy, Hà Nội',
     'ACTIVE',
     'seed',
     'seed');

INSERT INTO user_warehouses (user_id, warehouse_id)
VALUES ('22222222-2222-2222-2222-222222222222', '33333333-3333-3333-3333-333333333333');

INSERT INTO zones (id, warehouse_id, code, name, type, status, created_by, updated_by)
VALUES
    ('55555555-5555-5555-5555-555555555551', '33333333-3333-3333-3333-333333333333', 'RCV', 'Receiving Dock', 'RECEIVING', 'ACTIVE', 'seed', 'seed'),
    ('55555555-5555-5555-5555-555555555552', '33333333-3333-3333-3333-333333333333', 'STG', 'Main Storage', 'STORAGE', 'ACTIVE', 'seed', 'seed'),
    ('55555555-5555-5555-5555-555555555553', '33333333-3333-3333-3333-333333333333', 'PCK', 'Packing Station', 'PACKING', 'ACTIVE', 'seed', 'seed'),
    ('55555555-5555-5555-5555-555555555554', '33333333-3333-3333-3333-333333333333', 'SHP', 'Shipping Lane', 'SHIPPING', 'ACTIVE', 'seed', 'seed');

INSERT INTO locations (id, zone_id, warehouse_id, code, aisle, rack, shelf, bin, max_capacity, status, created_by, updated_by)
VALUES
    ('66666666-6666-6666-6666-666666666661', '55555555-5555-5555-5555-555555555551', '33333333-3333-3333-3333-333333333333',
     'A01-R01-S01-B01', '01', '01', '01', '01', 500, 'AVAILABLE', 'seed', 'seed'),
    ('66666666-6666-6666-6666-666666666662', '55555555-5555-5555-5555-555555555552', '33333333-3333-3333-3333-333333333333',
     'A02-R01-S01-B01', '02', '01', '01', '01', 1200, 'AVAILABLE', 'seed', 'seed'),
    ('66666666-6666-6666-6666-666666666663', '55555555-5555-5555-5555-555555555552', '33333333-3333-3333-3333-333333333333',
     'A02-R01-S01-B02', '02', '01', '01', '02', 1200, 'AVAILABLE', 'seed', 'seed'),
    ('66666666-6666-6666-6666-666666666664', '55555555-5555-5555-5555-555555555553', '33333333-3333-3333-3333-333333333333',
     'A03-R01-S01-B01', '03', '01', '01', '01', 200, 'AVAILABLE', 'seed', 'seed'),
    ('66666666-6666-6666-6666-666666666665', '55555555-5555-5555-5555-555555555554', '33333333-3333-3333-3333-333333333333',
     'A04-R01-S01-B01', '04', '01', '01', '01', 300, 'AVAILABLE', 'seed', 'seed');

INSERT INTO products (id, sku, barcode, name, description, unit_of_measure, tracking_type, min_stock_level, status, created_by, updated_by)
VALUES
    ('77777777-7777-7777-7777-777777777771', 'SKU-BOTTLE-500', '8930000000001', 'Chai PET 500ml',
     'Bao bì chai PET dùng cho nước uống', 'PCS', 'NONE', 100, 'ACTIVE', 'seed', 'seed'),
    ('77777777-7777-7777-7777-777777777772', 'SKU-CARTON-A4', '8930000000002', 'Thùng carton A4',
     'Thùng carton đóng gói tiêu chuẩn', 'PCS', 'BATCH', 50, 'ACTIVE', 'seed', 'seed'),
    ('77777777-7777-7777-7777-777777777773', 'SKU-SCANNER-01', '8930000000003', 'Máy quét mã vạch cầm tay',
     'Thiết bị quét barcode cho nhân viên kho', 'PCS', 'SERIAL', 5, 'ACTIVE', 'seed', 'seed');
