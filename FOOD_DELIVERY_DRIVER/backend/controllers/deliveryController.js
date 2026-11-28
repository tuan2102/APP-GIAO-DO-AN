// ============================================================
// controllers/deliveryController.js - Xác nhận giao hàng
// ============================================================
const { pool } = require('../config/database');
const { v4: uuidv4 } = require('uuid');

/**
 * POST /api/delivery/:orderId/confirm
 * Xác nhận giao hàng thành công kèm ảnh chụp
 */
const confirmDelivery = async (req, res, next) => {
  const connection = await pool.getConnection();
  try {
    await connection.beginTransaction();

    const orderId = req.params.orderId;
    const driverId = req.driver.id;
    const { otp_code, note } = req.body;

    // Kiểm tra đơn hàng
    const [orders] = await connection.query(
      `SELECT id, status, driver_id, otp_code FROM orders WHERE id = ? AND driver_id = ?`,
      [orderId, driverId]
    );

    if (orders.length === 0) {
      await connection.rollback();
      return res.status(404).json({ success: false, message: 'Không tìm thấy đơn hàng.' });
    }

    const order = orders[0];

    if (order.status !== 'delivering') {
      await connection.rollback();
      return res.status(400).json({
        success: false,
        message: 'Đơn hàng chưa ở trạng thái giao hàng.',
      });
    }

    // Kiểm tra OTP nếu có
    if (order.otp_code && otp_code && order.otp_code !== otp_code) {
      await connection.rollback();
      return res.status(400).json({
        success: false,
        message: 'Mã OTP không đúng. Vui lòng kiểm tra lại.',
      });
    }

    // Lưu ảnh xác nhận nếu có
    const photoUrl = req.file ? `/uploads/${req.file.filename}` : null;

    // Lưu xác nhận giao hàng
    await connection.query(
      `INSERT INTO delivery_confirmations 
       (order_id, driver_id, photo_url, note, confirmed_at) 
       VALUES (?, ?, ?, ?, NOW())`,
      [orderId, driverId, photoUrl, note || 'Giao hàng thành công']
    );

    // Cập nhật trạng thái đơn sang completed
    await connection.query(
      `UPDATE orders SET 
         status = 'completed', 
         completed_at = NOW(), 
         updated_at = NOW() 
       WHERE id = ?`,
      [orderId]
    );

    // Ghi lịch sử
    await connection.query(
      `INSERT INTO order_history (order_id, status, note, created_by) 
       VALUES (?, 'completed', ?, ?)`,
      [orderId, `Giao hàng thành công. ${note || ''}`.trim(), driverId]
    );

    // Cộng thu nhập
    const [orderInfo] = await connection.query(
      'SELECT delivery_fee FROM orders WHERE id = ?',
      [orderId]
    );

    await connection.query(
      `INSERT INTO earnings (driver_id, order_id, amount, type, earned_at) 
       VALUES (?, ?, ?, 'delivery_fee', NOW())
       ON DUPLICATE KEY UPDATE amount = VALUES(amount)`,
      [driverId, orderId, orderInfo[0].delivery_fee]
    );

    await connection.query(
      'UPDATE drivers SET total_deliveries = total_deliveries + 1 WHERE id = ?',
      [driverId]
    );

    await connection.commit();

    res.json({
      success: true,
      message: 'Xác nhận giao hàng thành công! Thu nhập đã được cộng vào tài khoản.',
      data: { photo_url: photoUrl },
    });
  } catch (error) {
    await connection.rollback();
    next(error);
  } finally {
    connection.release();
  }
};

/**
 * GET /api/delivery/:orderId/details
 * Lấy chi tiết xác nhận giao hàng
 */
const getDeliveryDetails = async (req, res, next) => {
  try {
    const [rows] = await pool.query(
      `SELECT dc.*, o.order_code, o.delivery_address, o.customer_name
       FROM delivery_confirmations dc
       JOIN orders o ON dc.order_id = o.id
       WHERE dc.order_id = ? AND dc.driver_id = ?`,
      [req.params.orderId, req.driver.id]
    );

    res.json({ success: true, data: rows[0] || null });
  } catch (error) {
    next(error);
  }
};

module.exports = { confirmDelivery, getDeliveryDetails };
