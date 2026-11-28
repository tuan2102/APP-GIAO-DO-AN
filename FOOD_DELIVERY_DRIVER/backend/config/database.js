// ============================================================
// config/database.js - Kết nối MySQL với connection pool
// ============================================================
const mysql = require('mysql2/promise');
require('dotenv').config();

// Tạo connection pool để tái sử dụng kết nối
const pool = mysql.createPool({
  host: process.env.DB_HOST || 'localhost',
  port: parseInt(process.env.DB_PORT) || 3306,
  user: process.env.DB_USER || 'root',
  password: process.env.DB_PASSWORD || '',
  database: process.env.DB_NAME || 'food_delivery_db',
  waitForConnections: true,
  connectionLimit: 10,       // Tối đa 10 kết nối đồng thời
  queueLimit: 0,
  enableKeepAlive: true,
  keepAliveInitialDelay: 0,
  timezone: '+07:00',        // Múi giờ Việt Nam
});

// Kiểm tra kết nối khi khởi động
async function testConnection() {
  try {
    const connection = await pool.getConnection();
    console.log('✅ Kết nối MySQL thành công!');
    console.log(`   Host: ${process.env.DB_HOST}:${process.env.DB_PORT}`);
    console.log(`   Database: ${process.env.DB_NAME}`);
    connection.release();
  } catch (error) {
    console.error('❌ Lỗi kết nối MySQL:', error.message);
    console.error('   Hãy kiểm tra lại thông tin trong file .env');
    process.exit(1); // Dừng server nếu không kết nối được DB
  }
}

/**
 * Tự bổ sung các cột mới cho database cũ (chạy mỗi lần khởi động, chạy lại nhiều lần vẫn an toàn)
 *  - orders.arrived_at       : thời điểm tài xế bấm "Đã đến quán"
 *  - orders.pickup_photo_url : ảnh món ăn tài xế chụp khi nhận đủ món
 */
async function ensureSchema() {
  const [cols] = await pool.query(
    `SELECT COLUMN_NAME AS name FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'orders'`
  );
  const existing = new Set(cols.map((c) => c.name));

  const migrations = [
    {
      column: 'arrived_at',
      sql: "ALTER TABLE orders ADD COLUMN arrived_at DATETIME NULL COMMENT 'Thời gian tài xế đến quán' AFTER accepted_at",
    },
    {
      column: 'pickup_photo_url',
      sql: "ALTER TABLE orders ADD COLUMN pickup_photo_url VARCHAR(255) NULL COMMENT 'Ảnh món ăn khi lấy hàng' AFTER otp_code",
    },
  ];

  for (const m of migrations) {
    if (!existing.has(m.column)) {
      await pool.query(m.sql);
      console.log(`🛠  Đã thêm cột orders.${m.column} vào database`);
    }
  }
}

module.exports = { pool, testConnection, ensureSchema };
