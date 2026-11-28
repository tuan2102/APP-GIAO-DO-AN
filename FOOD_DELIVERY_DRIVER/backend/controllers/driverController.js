// ============================================================
// controllers/driverController.js - Quản lý hồ sơ tài xế
// ============================================================
const { pool } = require('../config/database');
const { validationResult } = require('express-validator');
const path = require('path');

/**
 * GET /api/driver/profile
 * Lấy hồ sơ đầy đủ của tài xế
 */
const getProfile = async (req, res, next) => {
  try {
    const [rows] = await pool.query(
      `SELECT id, full_name, phone, email, vehicle_type, license_plate,
              avatar_url, status, is_online, rating, total_deliveries,
              created_at, last_login
       FROM drivers WHERE id = ?`,
      [req.driver.id]
    );

    if (rows.length === 0) {
      return res.status(404).json({ success: false, message: 'Không tìm thấy tài xế.' });
    }

    res.json({ success: true, data: { driver: rows[0] } });
  } catch (error) {
    next(error);
  }
};

/**
 * PUT /api/driver/profile
 * Cập nhật thông tin cá nhân
 */
const updateProfile = async (req, res, next) => {
  try {
    const errors = validationResult(req);
    if (!errors.isEmpty()) {
      return res.status(400).json({ success: false, errors: errors.array() });
    }

    const { full_name, email, vehicle_type, license_plate } = req.body;
    const driverId = req.driver.id;

    await pool.query(
      `UPDATE drivers SET 
         full_name = COALESCE(?, full_name),
         email = COALESCE(?, email),
         vehicle_type = COALESCE(?, vehicle_type),
         license_plate = COALESCE(?, license_plate),
         updated_at = NOW()
       WHERE id = ?`,
      [full_name, email, vehicle_type, license_plate, driverId]
    );

    const [updated] = await pool.query(
      `SELECT id, full_name, phone, email, vehicle_type, license_plate,
              avatar_url, status, is_online, rating, total_deliveries
       FROM drivers WHERE id = ?`,
      [driverId]
    );

    res.json({
      success: true,
      message: 'Cập nhật thông tin thành công.',
      data: { driver: updated[0] },
    });
  } catch (error) {
    next(error);
  }
};

/**
 * PUT /api/driver/avatar
 * Upload ảnh đại diện
 */
const updateAvatar = async (req, res, next) => {
  try {
    if (!req.file) {
      return res.status(400).json({ success: false, message: 'Vui lòng chọn ảnh.' });
    }

    const avatarUrl = `/uploads/${req.file.filename}`;
    await pool.query(
      'UPDATE drivers SET avatar_url = ?, updated_at = NOW() WHERE id = ?',
      [avatarUrl, req.driver.id]
    );

    res.json({
      success: true,
      message: 'Cập nhật ảnh đại diện thành công.',
      data: { avatar_url: avatarUrl },
    });
  } catch (error) {
    next(error);
  }
};

/**
 * PUT /api/driver/online-status
 * Bật/tắt trạng thái nhận đơn
 */
const toggleOnlineStatus = async (req, res, next) => {
  try {
    const { is_online } = req.body;
    if (typeof is_online !== 'boolean' && is_online !== 0 && is_online !== 1) {
      return res.status(400).json({ success: false, message: 'is_online phải là true/false.' });
    }

    await pool.query(
      'UPDATE drivers SET is_online = ?, updated_at = NOW() WHERE id = ?',
      [is_online ? 1 : 0, req.driver.id]
    );

    res.json({
      success: true,
      message: is_online ? 'Bạn đang nhận đơn hàng.' : 'Bạn đã tắt nhận đơn.',
      data: { is_online: is_online ? 1 : 0 },
    });
  } catch (error) {
    next(error);
  }
};

/**
 * GET /api/driver/dashboard
 * Thống kê nhanh cho trang chủ
 */
const getDashboard = async (req, res, next) => {
  try {
    const driverId = req.driver.id;

    // Lấy thông tin tài xế
    const [driverRows] = await pool.query(
      'SELECT id, full_name, avatar_url, is_online, rating, total_deliveries FROM drivers WHERE id = ?',
      [driverId]
    );

    // Thống kê hôm nay
    const [todayStats] = await pool.query(
      `SELECT 
         COUNT(*) as total_orders_today,
         COALESCE(SUM(delivery_fee), 0) as total_earnings_today
       FROM orders 
       WHERE driver_id = ? 
         AND status = 'completed'
         AND DATE(completed_at) = CURDATE()`,
      [driverId]
    );

    // Đơn hàng đang giao
    const [activeOrders] = await pool.query(
      `SELECT o.id, o.status, r.name as restaurant_name, 
              o.delivery_address, o.total_amount, o.delivery_fee
       FROM orders o
       LEFT JOIN restaurants r ON o.restaurant_id = r.id
       WHERE o.driver_id = ? AND o.status IN ('accepted', 'picked_up', 'delivering')
       ORDER BY o.updated_at DESC`,
      [driverId]
    );

    // Thông báo chưa đọc
    const [unreadNotif] = await pool.query(
      'SELECT COUNT(*) as count FROM notifications WHERE driver_id = ? AND is_read = 0',
      [driverId]
    );

    res.json({
      success: true,
      data: {
        driver: driverRows[0],
        stats: {
          total_orders_today: todayStats[0].total_orders_today,
          total_earnings_today: parseFloat(todayStats[0].total_earnings_today),
          active_orders_count: activeOrders.length,
          unread_notifications: unreadNotif[0].count,
        },
        active_orders: activeOrders,
      },
    });
  } catch (error) {
    next(error);
  }
};

module.exports = { getProfile, updateProfile, updateAvatar, toggleOnlineStatus, getDashboard };
