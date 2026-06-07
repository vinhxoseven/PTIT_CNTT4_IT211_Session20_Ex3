-- =============================================================
-- Script dữ liệu mẫu cho Inventory System
-- PostgreSQL
-- =============================================================
USE inventory_db;
-- Tạo user mẫu (password = "password123" đã được BCrypt encode)
INSERT IGNORE INTO app_users (username, password, email) VALUES
    ('alice', '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2uheWG/igi.', 'alice@example.com'),
    ('bob',   '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2uheWG/igi.', 'bob@example.com');

-- Tạo sản phẩm mẫu
INSERT IGNORE INTO products (name, price) VALUES
    ('Laptop Dell XPS 15',       25000000),
    ('Chuột Logitech MX Master', 1500000),
    ('Bàn phím Keychron K2',     2200000),
    ('Màn hình LG 27"',          8500000),
    ('Tai nghe Sony WH-1000XM5', 6800000);

-- =============================================================
-- Đơn hàng của alice (user id = 1)
-- Đơn 1: COMPLETED — Laptop + Chuột
-- Đơn 2: CANCELED  — Màn hình (bị hủy, không tính vào thống kê)
-- Đơn 3: COMPLETED — Bàn phím + Tai nghe
-- Đơn 4: PENDING   — Chuột (chưa xong, không tính vào thống kê)
-- =============================================================

INSERT INTO purchase_orders (order_date, status, user_id) VALUES
    ('2024-01-10 10:00:00', 'COMPLETED', 1),  -- id = 1
    ('2024-02-15 14:30:00', 'CANCELED',  1),  -- id = 2
    ('2024-03-20 09:15:00', 'COMPLETED', 1),  -- id = 3
    ('2024-04-05 16:00:00', 'PENDING',   1);  -- id = 4

-- Order items cho đơn 1 (COMPLETED)
INSERT INTO order_items (order_id, product_id, quantity, unit_price) VALUES
    (1, 1, 1, 25000000),  -- 1 Laptop
    (1, 2, 2, 1500000);   -- 2 Chuột

-- Order items cho đơn 2 (CANCELED — sẽ bị lọc ra bởi Stream API)
INSERT INTO order_items (order_id, product_id, quantity, unit_price) VALUES
    (2, 4, 1, 8500000);   -- 1 Màn hình

-- Order items cho đơn 3 (COMPLETED)
INSERT INTO order_items (order_id, product_id, quantity, unit_price) VALUES
    (3, 3, 1, 2200000),   -- 1 Bàn phím
    (3, 5, 1, 6800000),   -- 1 Tai nghe
    (3, 2, 1, 1500000);   -- 1 Chuột (trùng với đơn 1, distinct() sẽ lọc)

-- Order items cho đơn 4 (PENDING — sẽ bị lọc ra bởi Stream API)
INSERT INTO order_items (order_id, product_id, quantity, unit_price) VALUES
    (4, 2, 3, 1500000);   -- 3 Chuột

-- =============================================================
-- KẾT QUẢ MONG ĐỢI khi gọi GET /api/inventory/orders/my-summary
-- với user alice:
--
-- Chỉ tính đơn COMPLETED: đơn 1 và đơn 3
-- total_spent = (1*25000000) + (2*1500000) + (1*2200000) + (1*6800000) + (1*1500000)
--             = 25000000 + 3000000 + 2200000 + 6800000 + 1500000
--             = 38500000
--
-- purchased_items (distinct): 
--   ["Laptop Dell XPS 15", "Chuột Logitech MX Master", "Bàn phím Keychron K2", "Tai nghe Sony WH-1000XM5"]
--   (Chuột xuất hiện ở cả đơn 1 và 3 nhưng distinct() chỉ giữ 1 lần)
-- =============================================================
