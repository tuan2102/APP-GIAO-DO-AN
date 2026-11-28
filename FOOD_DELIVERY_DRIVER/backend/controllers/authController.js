// ============================================================
// controllers/authController.js - Xử lý đăng ký và đăng nhập
// ============================================================
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const { validationResult } = require('express-validator');
const { pool } = require('../config/database');

/**
 * Tạo JWT token cho tài xế
 */
const generateToken = (driver) => {
  return jwt.sign(
    {
      id: driver.id,
      phone: driver.phone,
      name: driver.full_name,
    },
    process.env.JWT_SECRET,
    { expiresIn: process.env.JWT_EXPIRES_IN || '7d' }
  );
};

/**
 * POST /api/auth/register
 * Đăng ký tài khoản tài xế mới
 */
const register = async (req, res, next) => {
  try {
    // Kiểm tra validation errors
    const errors = validationResult(req);
    if (!errors.isEmpty()) {
      return res.status(400).json({
        success: false,
        message: 'Dữ liệu không hợp lệ',
        errors: errors.array(),
      });
    }

    const { full_name, phone, password, email, vehicle_type, license_plate } = req.body;

    // Kiểm tra số điện thoại đã tồn tại chưa
    const [existingDrivers] = await pool.query(
      'SELECT id FROM drivers WHERE phone = ?',
      [phone]
    );

    if (existingDrivers.length > 0) {
      return res.status(409).json({
        success: false,
        message: 'Số điện thoại này đã được đăng ký.',
      });
    }

    // Mã hóa mật khẩu với salt rounds = 12
    const hashedPassword = await bcrypt.hash(password, 12);

    // Thêm tài xế vào database
    const [result] = await pool.query(
      `INSERT INTO drivers 
       (full_name, phone, password, email, vehicle_type, license_plate, status, is_online) 
       VALUES (?, ?, ?, ?, ?, ?, 'active', 0)`,
      [full_name, phone, hashedPassword, email || null, vehicle_type || 'motorbike', license_plate || null]
    );

    const driverId = result.insertId;

    // Lấy thông tin tài xế vừa tạo
    const [newDriver] = await pool.query(
      'SELECT id, full_name, phone, email, vehicle_type, license_plate, avatar_url, status, is_online, created_at FROM drivers WHERE id = ?',
      [driverId]
    );

    const driver = newDriver[0];
    const token = generateToken(driver);

    res.status(201).json({
      success: true,
      message: 'Đăng ký thành công! Chào mừng bạn.',
      data: {
        driver,
        token,
      },
    });
  } catch (error) {
    next(error);
  }
};

/**
 * POST /api/auth/login
 * Đăng nhập bằng số điện thoại và mật khẩu
 */
const login = async (req, res, next) => {
  try {
    const errors = validationResult(req);
    if (!errors.isEmpty()) {
      return res.status(400).json({
        success: false,
        message: 'Dữ liệu không hợp lệ',
        errors: errors.array(),
      });
    }

    const { phone, password } = req.body;

    // Tìm tài xế theo số điện thoại
    const [drivers] = await pool.query(
      'SELECT * FROM drivers WHERE phone = ?',
      [phone]
    );

    if (drivers.length === 0) {
      return res.status(401).json({
        success: false,
        message: 'Số điện thoại hoặc mật khẩu không đúng.',
      });
    }

    const driver = drivers[0];

    // Kiểm tra tài khoản có bị khóa không
    if (driver.status === 'suspended') {
      return res.status(403).json({
        success: false,
        message: 'Tài khoản của bạn đã bị tạm khóa. Vui lòng liên hệ hỗ trợ.',
      });
    }

    // So sánh mật khẩu
    const isPasswordValid = await bcrypt.compare(password, driver.password);
    if (!isPasswordValid) {
      return res.status(401).json({
        success: false,
        message: 'Số điện thoại hoặc mật khẩu không đúng.',
      });
    }

    // Cập nhật thời gian đăng nhập cuối
    await pool.query(
      'UPDATE drivers SET last_login = NOW() WHERE id = ?',
      [driver.id]
    );

    // Tạo token
    const token = generateToken(driver);

    // Trả về thông tin (không bao gồm password)
    const { password: _, ...driverData } = driver;

    res.json({
      success: true,
      message: 'Đăng nhập thành công!',
      data: {
        driver: driverData,
        token,
      },
    });
  } catch (error) {
    next(error);
  }
};

/**
 * POST /api/auth/logout
 * Đăng xuất (client xóa token)
 */
const logout = async (req, res) => {
  // JWT là stateless nên server không lưu trạng thái
  // Client có trách nhiệm xóa token
  res.json({
    success: true,
    message: 'Đăng xuất thành công.',
  });
};

/**
 * GET /api/auth/me
 * Lấy thông tin tài xế đang đăng nhập
 */
const getMe = async (req, res, next) => {
  try {
    const [drivers] = await pool.query(
      `SELECT id, full_name, phone, email, vehicle_type, license_plate, 
              avatar_url, status, is_online, rating, total_deliveries, 
              created_at, last_login 
       FROM drivers WHERE id = ?`,
      [req.driver.id]
    );

    if (drivers.length === 0) {
      return res.status(404).json({
        success: false,
        message: 'Không tìm thấy thông tin tài xế.',
      });
    }

    res.json({
      success: true,
      data: { driver: drivers[0] },
    });
  } catch (error) {
    next(error);
  }
};

module.exports = { register, login, logout, getMe };
