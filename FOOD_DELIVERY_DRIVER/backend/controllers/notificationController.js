// ============================================================
// controllers/notificationController.js - Quản lý thông báo
// ============================================================
const { pool } = require('../config/database');

/**
 * GET /api/notifications
 * Danh sách thông báo của tài xế
 */
const getNotifications = async (req, res, next) => {
  try {
    const driverId = req.driver.id;
    const page = parseInt(req.query.page) || 1;
    const limit = parseInt(req.query.limit) || 20;
    const offset = (page - 1) * limit;

    const [notifications] = await pool.query(
      `SELECT id, title, message, type, order_id, is_read, created_at
       FROM notifications
       WHERE driver_id = ?
       ORDER BY created_at DESC
       LIMIT ? OFFSET ?`,
      [driverId, limit, offset]
    );

    const [unreadCount] = await pool.query(
      'SELECT COUNT(*) as count FROM notifications WHERE driver_id = ? AND is_read = 0',
      [driverId]
    );

    res.json({
      success: true,
      data: {
        notifications,
        unread_count: unreadCount[0].count,
      },
    });
  } catch (error) {
    next(error);
  }
};

/**
 * PUT /api/notifications/:id/read
 * Đánh dấu đã đọc một thông báo
 */
const markAsRead = async (req, res, next) => {
  try {
    await pool.query(
      'UPDATE notifications SET is_read = 1, read_at = NOW() WHERE id = ? AND driver_id = ?',
      [req.params.id, req.driver.id]
    );

    res.json({ success: true, message: 'Đã đánh dấu đã đọc.' });
  } catch (error) {
    next(error);
  }
};

/**
 * PUT /api/notifications/read-all
 * Đánh dấu tất cả đã đọc
 */
const markAllAsRead = async (req, res, next) => {
  try {
    await pool.query(
      'UPDATE notifications SET is_read = 1, read_at = NOW() WHERE driver_id = ? AND is_read = 0',
      [req.driver.id]
    );

    res.json({ success: true, message: 'Đã đánh dấu tất cả là đã đọc.' });
  } catch (error) {
    next(error);
  }
};

module.exports = { getNotifications, markAsRead, markAllAsRead };
