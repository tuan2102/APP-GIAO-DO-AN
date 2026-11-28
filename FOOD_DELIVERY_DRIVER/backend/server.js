// ============================================================
// server.js - Điểm vào của ứng dụng Backend
// ============================================================
require('dotenv').config();
const express = require('express');
const cors = require('cors');
const path = require('path');

const { testConnection, ensureSchema } = require('./config/database');
const { errorHandler, notFound } = require('./middleware/errorHandler');

// Import routes
const authRoutes = require('./routes/auth');
const driverRoutes = require('./routes/driver');
const orderRoutes = require('./routes/orders');
const deliveryRoutes = require('./routes/delivery');
const earningsRoutes = require('./routes/earnings');
const notificationRoutes = require('./routes/notifications');
const chatRoutes = require('./routes/chat');

const app = express();
const PORT = process.env.PORT || 3000;

// ===== MIDDLEWARE =====
app.use(cors({
  origin: '*', // Cho phép tất cả origins (thay đổi khi production)
  methods: ['GET', 'POST', 'PUT', 'DELETE'],
  allowedHeaders: ['Content-Type', 'Authorization'],
}));

app.use(express.json({ limit: '10mb' }));
app.use(express.urlencoded({ extended: true, limit: '10mb' }));

// Phục vụ file ảnh đã upload
app.use('/uploads', express.static(path.join(__dirname, 'uploads')));

// ===== API ROUTES =====
app.use('/api/auth', authRoutes);
app.use('/api/driver', driverRoutes);
app.use('/api/orders', orderRoutes);
app.use('/api/delivery', deliveryRoutes);
app.use('/api/earnings', earningsRoutes);
app.use('/api/notifications', notificationRoutes);
app.use('/api/chat', chatRoutes);

// Trang chủ: cho biết server đang chạy và các API có sẵn
app.get('/', (req, res) => {
  res.json({
    success: true,
    message: 'Food Delivery Driver API đang hoạt động! Đây là API cho app, không phải trang web.',
    health: '/api/health',
    apis: [
      'POST /api/auth/register', 'POST /api/auth/login', 'GET /api/auth/me',
      'GET /api/driver/dashboard', 'GET /api/orders/available', 'GET /api/orders/my-orders',
      'POST /api/orders/:id/accept', 'POST /api/orders/:id/arrived', 'POST /api/orders/:id/pickup',
      'PUT /api/orders/:id/status', 'POST /api/delivery/:orderId/confirm',
      'GET /api/earnings/summary', 'GET /api/notifications', 'POST /api/chat/message',
    ],
  });
});

// Health check endpoint
app.get('/api/health', (req, res) => {
  res.json({
    success: true,
    message: 'Food Delivery Driver API đang hoạt động!',
    version: '1.0.0',
    timestamp: new Date().toISOString(),
  });
});

// ===== ERROR HANDLING =====
app.use(notFound);
app.use(errorHandler);

// ===== KHỞI ĐỘNG SERVER =====
async function startServer() {
  // Kiểm tra kết nối DB trước khi khởi động
  await testConnection();
  // Cập nhật cấu trúc bảng nếu database được tạo từ bản SQL cũ
  await ensureSchema();

  const server = app.listen(PORT);

  server.on('error', (err) => {
    if (err.code === 'EADDRINUSE') {
      console.error(`\n❌ Cổng ${PORT} đang bị chương trình khác sử dụng.`);
      console.error('   Có thể server đã được chạy ở một terminal khác.');
      console.error(`   Cách xử lý: tắt terminal đó (Ctrl+C), hoặc chạy lệnh sau để tìm và tắt tiến trình:`);
      console.error(`   Get-Process -Id (Get-NetTCPConnection -LocalPort ${PORT} -State Listen).OwningProcess | Stop-Process`);
      console.error('   Lưu ý: cổng 8080 là của Apache (XAMPP), không dùng cho backend.\n');
    } else {
      console.error('❌ Lỗi khởi động server:', err.message);
    }
    process.exit(1);
  });

  server.on('listening', () => {
    console.log('\n🚀 =========================================');
    console.log(`   Food Delivery Driver Backend`);
    console.log(`   Đang chạy tại: http://localhost:${PORT}`);
    console.log(`   Môi trường: ${process.env.NODE_ENV || 'development'}`);
    console.log('=========================================\n');
    console.log('📌 Danh sách API:');
    console.log(`   POST   /api/auth/register`);
    console.log(`   POST   /api/auth/login`);
    console.log(`   GET    /api/driver/dashboard`);
    console.log(`   GET    /api/orders/available`);
    console.log(`   POST   /api/orders/:id/accept`);
    console.log(`   PUT    /api/orders/:id/status`);
    console.log(`   POST   /api/delivery/:id/confirm`);
    console.log(`   GET    /api/earnings/summary`);
    console.log(`   POST   /api/chat/message`);
    console.log(`   GET    /api/health\n`);
  });
}

startServer().catch((err) => {
  console.error('❌ Không thể khởi động server:', err);
  process.exit(1);
});

module.exports = app;
