// ============================================================
// middleware/auth.js - Xác thực JWT token
// ============================================================
const jwt = require('jsonwebtoken');

/**
 * Middleware kiểm tra JWT token trong header Authorization
 * Header format: Authorization: Bearer <token>
 */
const authenticateToken = (req, res, next) => {
  const authHeader = req.headers['authorization'];
  const token = authHeader && authHeader.split(' ')[1]; // Lấy phần sau "Bearer "

  if (!token) {
    return res.status(401).json({
      success: false,
      message: 'Không có token xác thực. Vui lòng đăng nhập lại.',
    });
  }

  jwt.verify(token, process.env.JWT_SECRET, (err, decoded) => {
    if (err) {
      if (err.name === 'TokenExpiredError') {
        return res.status(401).json({
          success: false,
          message: 'Token đã hết hạn. Vui lòng đăng nhập lại.',
        });
      }
      return res.status(403).json({
        success: false,
        message: 'Token không hợp lệ.',
      });
    }

    // Lưu thông tin tài xế vào request để dùng ở controller
    req.driver = decoded;
    next();
  });
};

module.exports = { authenticateToken };
