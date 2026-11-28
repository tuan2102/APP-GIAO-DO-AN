// ============================================================
// middleware/errorHandler.js - Xử lý lỗi tập trung
// ============================================================

/**
 * Middleware xử lý lỗi toàn cục
 * Phải đặt sau tất cả routes
 */
const errorHandler = (err, req, res, next) => {
  console.error('❌ Lỗi server:', err);

  // Lỗi multer (upload file)
  if (err.code === 'LIMIT_FILE_SIZE') {
    return res.status(400).json({
      success: false,
      message: 'File quá lớn. Giới hạn 5MB.',
    });
  }

  // Lỗi MySQL
  if (err.code && err.code.startsWith('ER_')) {
    return res.status(500).json({
      success: false,
      message: 'Lỗi cơ sở dữ liệu.',
      error: process.env.NODE_ENV === 'development' ? err.message : undefined,
    });
  }

  // Lỗi validation
  if (err.name === 'ValidationError') {
    return res.status(400).json({
      success: false,
      message: err.message,
    });
  }

  // Lỗi mặc định
  res.status(err.status || 500).json({
    success: false,
    message: err.message || 'Lỗi server nội bộ.',
    error: process.env.NODE_ENV === 'development' ? err.stack : undefined,
  });
};

/**
 * Middleware xử lý route không tồn tại
 */
const notFound = (req, res) => {
  res.status(404).json({
    success: false,
    message: `Route không tồn tại: ${req.method} ${req.originalUrl}`,
  });
};

module.exports = { errorHandler, notFound };
