-- ============================================================
-- food_delivery_db.sql
-- Cơ sở dữ liệu cho ứng dụng Tài Xế Giao Đồ Ăn
-- Chạy file này trong MySQL Workbench hoặc phpMyAdmin
-- ============================================================

-- Tạo database
CREATE DATABASE IF NOT EXISTS food_delivery_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE food_delivery_db;

-- ============================================================
-- BẢNG: drivers (Tài xế)
-- ============================================================
CREATE TABLE IF NOT EXISTS drivers (
  id              INT AUTO_INCREMENT PRIMARY KEY,
  full_name       VARCHAR(100) NOT NULL COMMENT 'Họ và tên',
  phone           VARCHAR(15) NOT NULL UNIQUE COMMENT 'Số điện thoại (dùng đăng nhập)',
  password        VARCHAR(255) NOT NULL COMMENT 'Mật khẩu đã mã hóa bcrypt',
  email           VARCHAR(100) UNIQUE COMMENT 'Email (tùy chọn)',
  avatar_url      VARCHAR(255) COMMENT 'Đường dẫn ảnh đại diện',
  vehicle_type    ENUM('motorbike', 'bicycle', 'car') DEFAULT 'motorbike' COMMENT 'Loại phương tiện',
  license_plate   VARCHAR(20) COMMENT 'Biển số xe',
  status          ENUM('active', 'suspended', 'inactive') DEFAULT 'active' COMMENT 'Trạng thái tài khoản',
  is_online       TINYINT(1) DEFAULT 0 COMMENT '1=đang nhận đơn, 0=ngoại tuyến',
  rating          DECIMAL(3,2) DEFAULT 5.00 COMMENT 'Điểm đánh giá trung bình',
  total_deliveries INT DEFAULT 0 COMMENT 'Tổng số đơn đã giao',
  last_login      DATETIME COMMENT 'Thời gian đăng nhập cuối',
  created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- BẢNG: customers (Khách hàng)
-- ============================================================
CREATE TABLE IF NOT EXISTS customers (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  full_name   VARCHAR(100) NOT NULL COMMENT 'Tên khách hàng',
  phone       VARCHAR(15) NOT NULL UNIQUE COMMENT 'Số điện thoại',
  email       VARCHAR(100) UNIQUE,
  address     TEXT COMMENT 'Địa chỉ mặc định',
  avatar_url  VARCHAR(255),
  status      ENUM('active', 'suspended') DEFAULT 'active',
  created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- BẢNG: restaurants (Nhà hàng)
-- ============================================================
CREATE TABLE IF NOT EXISTS restaurants (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  name        VARCHAR(150) NOT NULL COMMENT 'Tên nhà hàng',
  phone       VARCHAR(15) NOT NULL COMMENT 'Số điện thoại nhà hàng',
  email       VARCHAR(100),
  address     TEXT NOT NULL COMMENT 'Địa chỉ nhà hàng',
  lat         DECIMAL(10,8) COMMENT 'Vĩ độ',
  lng         DECIMAL(11,8) COMMENT 'Kinh độ',
  image_url   VARCHAR(255) COMMENT 'Ảnh nhà hàng',
  category    VARCHAR(100) COMMENT 'Loại ẩm thực (cơm, bún, lẩu...)',
  rating      DECIMAL(3,2) DEFAULT 4.50,
  is_open     TINYINT(1) DEFAULT 1 COMMENT '1=đang mở, 0=đóng cửa',
  status      ENUM('active', 'suspended') DEFAULT 'active',
  created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- BẢNG: menu_items (Món ăn)
-- ============================================================
CREATE TABLE IF NOT EXISTS menu_items (
  id              INT AUTO_INCREMENT PRIMARY KEY,
  restaurant_id   INT NOT NULL,
  name            VARCHAR(150) NOT NULL COMMENT 'Tên món ăn',
  description     TEXT,
  price           DECIMAL(10,2) NOT NULL COMMENT 'Giá món',
  image_url       VARCHAR(255),
  category        VARCHAR(100) COMMENT 'Danh mục món',
  is_available    TINYINT(1) DEFAULT 1,
  created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (restaurant_id) REFERENCES restaurants(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- BẢNG: orders (Đơn hàng) - bảng trung tâm
-- ============================================================
CREATE TABLE IF NOT EXISTS orders (
  id                INT AUTO_INCREMENT PRIMARY KEY,
  order_code        VARCHAR(20) NOT NULL UNIQUE COMMENT 'Mã đơn hàng hiển thị (VD: DH001234)',
  restaurant_id     INT NOT NULL COMMENT 'Nhà hàng',
  customer_id       INT COMMENT 'Khách hàng (có thể null nếu đặt ẩn danh)',
  driver_id         INT COMMENT 'Tài xế nhận đơn (null = chưa có tài xế)',
  
  -- Thông tin khách hàng (copy để lưu trữ lâu dài)
  customer_name     VARCHAR(100) NOT NULL COMMENT 'Tên khách hàng',
  customer_phone    VARCHAR(15) NOT NULL COMMENT 'SĐT khách hàng',
  
  -- Địa chỉ
  pickup_address    TEXT NOT NULL COMMENT 'Địa chỉ lấy hàng (nhà hàng)',
  delivery_address  TEXT NOT NULL COMMENT 'Địa chỉ giao hàng (khách hàng)',
  pickup_lat        DECIMAL(10,8) COMMENT 'Tọa độ điểm lấy hàng',
  pickup_lng        DECIMAL(11,8),
  delivery_lat      DECIMAL(10,8) COMMENT 'Tọa độ điểm giao hàng',
  delivery_lng      DECIMAL(11,8),
  
  -- Giá tiền
  subtotal          DECIMAL(10,2) NOT NULL COMMENT 'Tổng giá món ăn',
  delivery_fee      DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT 'Phí giao hàng (thu nhập tài xế)',
  discount          DECIMAL(10,2) DEFAULT 0 COMMENT 'Giảm giá',
  total_amount      DECIMAL(10,2) NOT NULL COMMENT 'Tổng tiền khách trả',
  
  -- Trạng thái
  status            ENUM('pending','accepted','picked_up','delivering','completed','cancelled') 
                    DEFAULT 'pending' COMMENT 'Trạng thái đơn hàng',
  
  -- OTP xác nhận giao hàng
  otp_code          VARCHAR(10) COMMENT 'Mã OTP xác nhận (nếu dùng)',
  pickup_photo_url  VARCHAR(255) COMMENT 'Ảnh món ăn tài xế chụp khi lấy hàng',
  
  -- Ghi chú
  note              TEXT COMMENT 'Ghi chú của khách',
  cancel_reason     TEXT COMMENT 'Lý do hủy đơn',
  
  -- Timestamps theo từng trạng thái
  accepted_at       DATETIME COMMENT 'Thời gian tài xế nhận đơn',
  arrived_at        DATETIME COMMENT 'Thời gian tài xế đến quán',
  picked_up_at      DATETIME COMMENT 'Thời gian lấy hàng xong',
  delivering_at     DATETIME COMMENT 'Thời gian bắt đầu giao',
  completed_at      DATETIME COMMENT 'Thời gian giao xong',
  cancelled_at      DATETIME COMMENT 'Thời gian hủy',
  
  created_at        DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT 'Thời gian tạo đơn',
  updated_at        DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  
  FOREIGN KEY (restaurant_id) REFERENCES restaurants(id),
  FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE SET NULL,
  FOREIGN KEY (driver_id) REFERENCES drivers(id) ON DELETE SET NULL,
  
  INDEX idx_status (status),
  INDEX idx_driver_id (driver_id),
  INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- BẢNG: order_details (Chi tiết món ăn trong đơn)
-- ============================================================
CREATE TABLE IF NOT EXISTS order_details (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  order_id      INT NOT NULL,
  menu_item_id  INT COMMENT 'Món ăn (có thể null nếu món đã bị xóa)',
  item_name     VARCHAR(150) NOT NULL COMMENT 'Tên món (copy để lưu trữ)',
  quantity      INT NOT NULL DEFAULT 1 COMMENT 'Số lượng',
  unit_price    DECIMAL(10,2) NOT NULL COMMENT 'Đơn giá tại thời điểm đặt',
  total_price   DECIMAL(10,2) NOT NULL COMMENT 'Thành tiền',
  note          TEXT COMMENT 'Ghi chú riêng cho món',
  
  FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
  FOREIGN KEY (menu_item_id) REFERENCES menu_items(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- BẢNG: order_history (Lịch sử trạng thái đơn hàng)
-- ============================================================
CREATE TABLE IF NOT EXISTS order_history (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  order_id    INT NOT NULL,
  status      VARCHAR(50) NOT NULL COMMENT 'Trạng thái ghi nhận',
  note        TEXT COMMENT 'Ghi chú khi chuyển trạng thái',
  created_by  INT COMMENT 'ID tài xế thực hiện',
  created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
  
  FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
  FOREIGN KEY (created_by) REFERENCES drivers(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- BẢNG: delivery_confirmations (Xác nhận giao hàng)
-- ============================================================
CREATE TABLE IF NOT EXISTS delivery_confirmations (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  order_id      INT NOT NULL UNIQUE COMMENT 'Mỗi đơn chỉ có 1 xác nhận',
  driver_id     INT NOT NULL,
  photo_url     VARCHAR(255) COMMENT 'Ảnh chụp xác nhận',
  note          TEXT COMMENT 'Ghi chú khi giao',
  confirmed_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
  
  FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
  FOREIGN KEY (driver_id) REFERENCES drivers(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- BẢNG: earnings (Thu nhập tài xế)
-- ============================================================
CREATE TABLE IF NOT EXISTS earnings (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  driver_id   INT NOT NULL,
  order_id    INT UNIQUE COMMENT 'Mỗi đơn chỉ cộng thu nhập 1 lần',
  amount      DECIMAL(10,2) NOT NULL COMMENT 'Số tiền thu nhập',
  type        ENUM('delivery_fee', 'bonus', 'tip') DEFAULT 'delivery_fee' COMMENT 'Loại thu nhập',
  earned_at   DATETIME DEFAULT CURRENT_TIMESTAMP,
  
  FOREIGN KEY (driver_id) REFERENCES drivers(id),
  FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE SET NULL,
  
  INDEX idx_driver_earned (driver_id, earned_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- BẢNG: notifications (Thông báo)
-- ============================================================
CREATE TABLE IF NOT EXISTS notifications (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  driver_id   INT NOT NULL,
  title       VARCHAR(200) NOT NULL COMMENT 'Tiêu đề thông báo',
  message     TEXT NOT NULL COMMENT 'Nội dung thông báo',
  type        VARCHAR(50) COMMENT 'Loại: order_new, order_accepted, order_completed...',
  order_id    INT COMMENT 'Liên kết đến đơn hàng (nếu có)',
  is_read     TINYINT(1) DEFAULT 0 COMMENT '0=chưa đọc, 1=đã đọc',
  read_at     DATETIME COMMENT 'Thời gian đọc',
  created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
  
  FOREIGN KEY (driver_id) REFERENCES drivers(id) ON DELETE CASCADE,
  FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE SET NULL,
  
  INDEX idx_driver_unread (driver_id, is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- BẢNG: chat_messages (Lịch sử chatbot AI)
-- ============================================================
CREATE TABLE IF NOT EXISTS chat_messages (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  driver_id   INT NOT NULL,
  session_id  VARCHAR(100) NOT NULL COMMENT 'ID phiên hội thoại',
  role        ENUM('user', 'assistant') NOT NULL COMMENT 'Người gửi tin',
  content     TEXT NOT NULL COMMENT 'Nội dung tin nhắn',
  created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
  
  FOREIGN KEY (driver_id) REFERENCES drivers(id) ON DELETE CASCADE,
  
  INDEX idx_driver_session (driver_id, session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- DỮ LIỆU MẪU - NHẬP ĐỂ KIỂM THỬ
-- ============================================================

-- Nhà hàng mẫu
INSERT INTO restaurants (name, phone, email, address, lat, lng, category, rating) VALUES
('Cơm Tấm Sài Gòn', '0901234567', 'comtam@gmail.com', '123 Nguyễn Trãi, Quận 1, TP.HCM', 10.7731, 106.6927, 'Cơm', 4.8),
('Phở Hà Nội', '0902345678', 'pho@gmail.com', '45 Lê Lợi, Quận 1, TP.HCM', 10.7745, 106.7013, 'Phở', 4.6),
('Bún Bò Huế Ngon', '0903456789', 'bunbo@gmail.com', '78 Trần Hưng Đạo, Quận 5, TP.HCM', 10.7515, 106.6734, 'Bún', 4.7),
('Pizza Garden', '0904567890', 'pizza@gmail.com', '200 Lý Tự Trọng, Quận 1, TP.HCM', 10.7725, 106.6980, 'Pizza', 4.5),
('Lẩu Thái Xiêm', '0905678901', 'lauthai@gmail.com', '55 Nguyễn Đình Chiểu, Quận 3, TP.HCM', 10.7813, 106.6889, 'Lẩu', 4.9);

-- Món ăn mẫu
INSERT INTO menu_items (restaurant_id, name, description, price, category) VALUES
(1, 'Cơm tấm sườn bì chả', 'Cơm tấm với sườn nướng, bì, chả trứng', 55000, 'Cơm tấm'),
(1, 'Cơm tấm sườn đặc biệt', 'Sườn cốt lết + trứng ốp la + bì', 65000, 'Cơm tấm'),
(1, 'Cơm tấm gà nướng', 'Gà nướng mật ong thơm ngon', 50000, 'Cơm tấm'),
(2, 'Phở bò tái chín', 'Phở bò truyền thống Hà Nội', 60000, 'Phở'),
(2, 'Phở gà', 'Phở gà nước dùng ngọt thanh', 55000, 'Phở'),
(3, 'Bún bò Huế đặc biệt', 'Bún bò với giò heo, chả cua', 65000, 'Bún'),
(4, 'Pizza Margherita', 'Pizza phô mai + cà chua', 120000, 'Pizza'),
(5, 'Lẩu Thái hải sản', 'Lẩu Thái chua cay với tôm cua mực', 250000, 'Lẩu');

-- Khách hàng mẫu
INSERT INTO customers (full_name, phone, email, address) VALUES
('Nguyễn Thị Hoa', '0911111111', 'hoa@gmail.com', '10 Phan Xích Long, Phú Nhuận, TP.HCM'),
('Trần Văn Nam', '0922222222', 'nam@gmail.com', '25 Hoàng Diệu, Quận 4, TP.HCM'),
('Lê Thị Mai', '0933333333', 'mai@gmail.com', '88 Đinh Tiên Hoàng, Bình Thạnh, TP.HCM'),
('Phạm Minh Tuấn', '0944444444', 'tuan@gmail.com', '33 Cộng Hòa, Tân Bình, TP.HCM'),
('Hoàng Thị Lan', '0955555555', 'lan@gmail.com', '15 Phan Văn Hân, Bình Thạnh, TP.HCM');

-- Tài xế mẫu (password: "password123" đã bcrypt)
-- Hash bcrypt (cost 12) của "password123"
INSERT INTO drivers (full_name, phone, password, email, vehicle_type, license_plate, status, is_online, rating, total_deliveries) VALUES
('Nguyễn Văn Tài', '0966666666', '$2a$12$rVUYxotmLYeWhQcARRXhJey7.QMWKATf1r0j/8BfMrWqv3u.oBQ0u', 'tai@gmail.com', 'motorbike', '59X1-12345', 'active', 1, 4.85, 125),
('Trần Thị Bình', '0977777777', '$2a$12$rVUYxotmLYeWhQcARRXhJey7.QMWKATf1r0j/8BfMrWqv3u.oBQ0u', 'binh@gmail.com', 'motorbike', '59P2-67890', 'active', 0, 4.70, 89);

-- Đơn hàng mẫu
INSERT INTO orders (
  order_code, restaurant_id, customer_id, driver_id,
  customer_name, customer_phone,
  pickup_address, delivery_address,
  pickup_lat, pickup_lng, delivery_lat, delivery_lng,
  subtotal, delivery_fee, total_amount,
  status, note, created_at
) VALUES
(
  'DH202401001', 1, 1, NULL,
  'Nguyễn Thị Hoa', '0911111111',
  '123 Nguyễn Trãi, Quận 1, TP.HCM', '10 Phan Xích Long, Phú Nhuận, TP.HCM',
  10.7731, 106.6927, 10.8013, 106.6845,
  110000, 20000, 130000,
  'pending', 'Ít ớt, thêm rau sống', NOW()
),
(
  'DH202401002', 2, 2, NULL,
  'Trần Văn Nam', '0922222222',
  '45 Lê Lợi, Quận 1, TP.HCM', '25 Hoàng Diệu, Quận 4, TP.HCM',
  10.7745, 106.7013, 10.7532, 106.7069,
  60000, 15000, 75000,
  'pending', 'Phở không hành', NOW()
),
(
  'DH202401003', 3, 3, 1,
  'Lê Thị Mai', '0933333333',
  '78 Trần Hưng Đạo, Quận 5, TP.HCM', '88 Đinh Tiên Hoàng, Bình Thạnh, TP.HCM',
  10.7515, 106.6734, 10.8098, 106.7141,
  65000, 25000, 90000,
  'delivering', 'Giao trước 12h', DATE_SUB(NOW(), INTERVAL 30 MINUTE)
);

-- Chi tiết đơn hàng mẫu
INSERT INTO order_details (order_id, menu_item_id, item_name, quantity, unit_price, total_price) VALUES
(1, 1, 'Cơm tấm sườn bì chả', 2, 55000, 110000),
(2, 4, 'Phở bò tái chín', 1, 60000, 60000),
(3, 6, 'Bún bò Huế đặc biệt', 1, 65000, 65000);

-- Lịch sử đơn hàng mẫu
INSERT INTO order_history (order_id, status, note, created_by) VALUES
(3, 'pending', 'Đơn hàng được tạo', NULL),
(3, 'accepted', 'Tài xế Nguyễn Văn Tài đã nhận đơn', 1),
(3, 'picked_up', 'Đã lấy hàng từ Bún Bò Huế Ngon', 1),
(3, 'delivering', 'Đang trên đường giao hàng', 1);

-- Thu nhập mẫu cho tài xế 1 (các đơn trước đây)
INSERT INTO earnings (driver_id, order_id, amount, type, earned_at) VALUES
(1, NULL, 20000, 'delivery_fee', DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(1, NULL, 25000, 'delivery_fee', DATE_SUB(NOW(), INTERVAL 4 HOUR)),
(1, NULL, 18000, 'delivery_fee', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(1, NULL, 22000, 'delivery_fee', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(1, NULL, 30000, 'delivery_fee', DATE_SUB(NOW(), INTERVAL 2 DAY));

-- Thông báo mẫu
INSERT INTO notifications (driver_id, title, message, type, order_id) VALUES
(1, 'Chào mừng! 👋', 'Chào mừng Nguyễn Văn Tài đến với ứng dụng Giao Hàng. Chúc bạn giao hàng vui vẻ!', 'welcome', NULL),
(1, 'Đơn hàng mới! 🛵', 'Có đơn hàng mới gần bạn. Nhấn để xem chi tiết!', 'order_new', 1),
(1, 'Giao hàng thành công 🎉', 'Bạn đã hoàn thành giao hàng. Thu nhập +25,000đ đã được cộng!', 'order_completed', NULL);

-- ============================================================
-- HIỂN THỊ KẾT QUẢ KIỂM TRA
-- ============================================================
SELECT '✅ Database tạo thành công!' AS result;
SELECT COUNT(*) as 'Số nhà hàng' FROM restaurants;
SELECT COUNT(*) as 'Số tài xế' FROM drivers;
SELECT COUNT(*) as 'Số khách hàng' FROM customers;
SELECT COUNT(*) as 'Số đơn hàng' FROM orders;
