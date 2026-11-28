// ============================================================
// controllers/orderController.js - Quản lý đơn hàng
// ============================================================
const fs = require('fs');
const { pool } = require('../config/database');

/** Xóa ảnh vừa upload khi request bị từ chối, tránh để rác trong thư mục uploads/ */
function removeUploadedFile(file) {
  if (file && file.path) fs.unlink(file.path, () => {});
}

// Toạ độ điểm lấy hàng: ưu tiên toạ độ ghi trên đơn, không có thì lấy toạ độ nhà hàng
const PICKUP_LAT = 'COALESCE(o.pickup_lat, r.lat)';
const PICKUP_LNG = 'COALESCE(o.pickup_lng, r.lng)';

/**
 * GET /api/orders/available?lat=..&lng=..&radius_km=..
 * Danh sách đơn đang chờ tài xế nhận (PENDING).
 *  - Có lat/lng: chỉ lấy đơn có quán nằm trong bán kính radius_km (mặc định 10km),
 *    sắp xếp từ gần đến xa, kèm distance_km (tài xế -> quán).
 *  - Không có lat/lng: trả về tất cả như trước.
 *  - Luôn bỏ qua những đơn chính tài xế này đã từ chối.
 */
const getAvailableOrders = async (req, res, next) => {
  try {
    const lat = parseFloat(req.query.lat);
    const lng = parseFloat(req.query.lng);
    const hasLocation = Number.isFinite(lat) && Number.isFinite(lng)
      && Math.abs(lat) <= 90 && Math.abs(lng) <= 180;

    let radiusKm = parseFloat(req.query.radius_km);
    if (!Number.isFinite(radiusKm)) radiusKm = 10;
    radiusKm = Math.min(Math.max(radiusKm, 0.5), 50);

    const params = [];

    // Khoảng cách tài xế -> quán (công thức Haversine, bán kính Trái Đất 6371km)
    let driverDistanceSql = 'NULL';
    if (hasLocation) {
      driverDistanceSql = `ROUND(6371 * ACOS(LEAST(1, GREATEST(-1,
          COS(RADIANS(?)) * COS(RADIANS(${PICKUP_LAT})) * COS(RADIANS(${PICKUP_LNG}) - RADIANS(?))
          + SIN(RADIANS(?)) * SIN(RADIANS(${PICKUP_LAT}))))), 2)`;
      params.push(lat, lng, lat);
    }

    // Quãng đường quán -> khách (đường chim bay) để tài xế ước lượng chuyến
    const tripDistanceSql = `ROUND(6371 * ACOS(LEAST(1, GREATEST(-1,
        COS(RADIANS(${PICKUP_LAT})) * COS(RADIANS(o.delivery_lat)) * COS(RADIANS(o.delivery_lng) - RADIANS(${PICKUP_LNG}))
        + SIN(RADIANS(${PICKUP_LAT})) * SIN(RADIANS(o.delivery_lat))))), 2)`;

    params.push(req.driver.id);
    if (hasLocation) params.push(radiusKm);

    const [orders] = await pool.query(
      `SELECT
         o.id, o.order_code, o.status, o.total_amount, o.delivery_fee,
         o.pickup_address, o.delivery_address,
         o.pickup_lat, o.pickup_lng, o.delivery_lat, o.delivery_lng,
         o.customer_name, o.customer_phone, o.note, o.created_at,
         r.id as restaurant_id, r.name as restaurant_name,
         r.phone as restaurant_phone, r.address as restaurant_address,
         r.lat as restaurant_lat, r.lng as restaurant_lng,
         ${driverDistanceSql} AS distance_km,
         ${tripDistanceSql} AS delivery_distance_km
       FROM orders o
       LEFT JOIN restaurants r ON o.restaurant_id = r.id
       WHERE o.status = 'pending' AND o.driver_id IS NULL
         AND NOT EXISTS (
           SELECT 1 FROM order_history h
           WHERE h.order_id = o.id AND h.status = 'rejected' AND h.created_by = ?
         )
       ${hasLocation ? 'HAVING distance_km IS NOT NULL AND distance_km <= ?' : ''}
       ORDER BY ${hasLocation ? 'distance_km ASC' : 'o.created_at DESC'}`,
      params
    );

    res.json({
      success: true,
      data: {
        orders,
        total: orders.length,
        radius_km: hasLocation ? radiusKm : null,
      },
    });
  } catch (error) {
    next(error);
  }
};

/**
 * GET /api/orders/my-orders
 * Đơn hàng của tài xế đang xử lý
 */
const getMyActiveOrders = async (req, res, next) => {
  try {
    const [orders] = await pool.query(
      `SELECT 
         o.id, o.order_code, o.status, o.total_amount, o.delivery_fee,
         o.pickup_address, o.delivery_address,
         o.pickup_lat, o.pickup_lng, o.delivery_lat, o.delivery_lng,
         o.customer_name, o.customer_phone, o.note,
         o.created_at, o.accepted_at, o.arrived_at, o.picked_up_at, o.delivering_at, o.completed_at,
         o.pickup_photo_url,
         r.name as restaurant_name, r.phone as restaurant_phone,
         r.address as restaurant_address, r.lat as restaurant_lat, r.lng as restaurant_lng
       FROM orders o
       LEFT JOIN restaurants r ON o.restaurant_id = r.id
       WHERE o.driver_id = ? AND o.status IN ('accepted', 'picked_up', 'delivering')
       ORDER BY o.updated_at DESC`,
      [req.driver.id]
    );

    res.json({
      success: true,
      data: { orders, total: orders.length },
    });
  } catch (error) {
    next(error);
  }
};

/**
 * GET /api/orders/history
 * Lịch sử đơn hàng đã hoàn thành hoặc đã hủy
 */
const getOrderHistory = async (req, res, next) => {
  try {
    const page = parseInt(req.query.page) || 1;
    const limit = parseInt(req.query.limit) || 20;
    const offset = (page - 1) * limit;

    const [orders] = await pool.query(
      `SELECT 
         o.id, o.order_code, o.status, o.total_amount, o.delivery_fee,
         o.delivery_address, o.customer_name,
         o.created_at, o.completed_at,
         r.name as restaurant_name
       FROM orders o
       LEFT JOIN restaurants r ON o.restaurant_id = r.id
       WHERE o.driver_id = ? AND o.status IN ('completed', 'cancelled')
       ORDER BY o.updated_at DESC
       LIMIT ? OFFSET ?`,
      [req.driver.id, limit, offset]
    );

    const [countResult] = await pool.query(
      `SELECT COUNT(*) as total FROM orders 
       WHERE driver_id = ? AND status IN ('completed', 'cancelled')`,
      [req.driver.id]
    );

    res.json({
      success: true,
      data: {
        orders,
        pagination: {
          total: countResult[0].total,
          page,
          limit,
          total_pages: Math.ceil(countResult[0].total / limit),
        },
      },
    });
  } catch (error) {
    next(error);
  }
};

/**
 * GET /api/orders/:id
 * Chi tiết một đơn hàng
 */
const getOrderById = async (req, res, next) => {
  try {
    const [orders] = await pool.query(
      `SELECT 
         o.*, 
         r.name as restaurant_name, r.phone as restaurant_phone,
         r.address as restaurant_address, r.lat as restaurant_lat, r.lng as restaurant_lng
       FROM orders o
       LEFT JOIN restaurants r ON o.restaurant_id = r.id
       WHERE o.id = ?`,
      [req.params.id]
    );

    if (orders.length === 0) {
      return res.status(404).json({ success: false, message: 'Không tìm thấy đơn hàng.' });
    }

    // Lấy chi tiết món ăn
    const [items] = await pool.query(
      // Ưu tiên tên món lưu trong đơn (đúng tại thời điểm đặt); món không thuộc menu vẫn có tên
      `SELECT od.id, od.order_id, od.menu_item_id, od.quantity, od.unit_price, od.total_price, od.note,
              COALESCE(NULLIF(od.item_name, ''), mi.name, 'Món ăn') AS item_name,
              mi.image_url
       FROM order_details od
       LEFT JOIN menu_items mi ON od.menu_item_id = mi.id
       WHERE od.order_id = ?`,
      [req.params.id]
    );

    // Lịch sử trạng thái
    const [history] = await pool.query(
      'SELECT * FROM order_history WHERE order_id = ? ORDER BY created_at ASC, id ASC',
      [req.params.id]
    );

    res.json({
      success: true,
      data: {
        order: orders[0],
        items,
        history,
      },
    });
  } catch (error) {
    next(error);
  }
};

/**
 * POST /api/orders/:id/accept
 * Tài xế nhận đơn hàng - có kiểm tra race condition
 */
const acceptOrder = async (req, res, next) => {
  const connection = await pool.getConnection();
  try {
    await connection.beginTransaction();

    const orderId = req.params.id;
    const driverId = req.driver.id;

    // Lock dòng để tránh race condition (2 tài xế cùng nhận)
    const [orders] = await connection.query(
      'SELECT id, status, driver_id FROM orders WHERE id = ? FOR UPDATE',
      [orderId]
    );

    if (orders.length === 0) {
      await connection.rollback();
      return res.status(404).json({ success: false, message: 'Không tìm thấy đơn hàng.' });
    }

    const order = orders[0];

    if (order.status !== 'pending') {
      await connection.rollback();
      return res.status(409).json({
        success: false,
        message: 'Đơn hàng này đã được tài xế khác nhận rồi.',
      });
    }

    if (order.driver_id !== null) {
      await connection.rollback();
      return res.status(409).json({
        success: false,
        message: 'Đơn hàng này đã có tài xế nhận.',
      });
    }

    // Cập nhật trạng thái đơn
    await connection.query(
      `UPDATE orders SET 
         driver_id = ?, status = 'accepted', accepted_at = NOW(), updated_at = NOW() 
       WHERE id = ?`,
      [driverId, orderId]
    );

    // Ghi lịch sử trạng thái
    await connection.query(
      `INSERT INTO order_history (order_id, status, note, created_by) 
       VALUES (?, 'accepted', 'Tài xế đã nhận đơn hàng', ?)`,
      [orderId, driverId]
    );

    // Tạo thông báo cho tài xế
    await connection.query(
      `INSERT INTO notifications (driver_id, title, message, type, order_id) 
       VALUES (?, 'Đã nhận đơn hàng', 'Bạn vừa nhận đơn hàng thành công. Hãy đến lấy hàng!', 'order_accepted', ?)`,
      [driverId, orderId]
    );

    await connection.commit();

    res.json({
      success: true,
      message: 'Nhận đơn hàng thành công! Hãy đến lấy hàng.',
    });
  } catch (error) {
    await connection.rollback();
    next(error);
  } finally {
    connection.release();
  }
};

/**
 * POST /api/orders/:id/reject
 * Từ chối đơn hàng
 */
const rejectOrder = async (req, res, next) => {
  try {
    const orderId = req.params.id;
    const { reason } = req.body;

    const [orders] = await pool.query(
      'SELECT id, status FROM orders WHERE id = ? AND status = ?',
      [orderId, 'pending']
    );

    if (orders.length === 0) {
      return res.status(404).json({
        success: false,
        message: 'Đơn hàng không tồn tại hoặc không thể từ chối.',
      });
    }

    // Ghi lịch sử từ chối (không thay đổi trạng thái đơn, để tài xế khác nhận)
    await pool.query(
      `INSERT INTO order_history (order_id, status, note, created_by) 
       VALUES (?, 'rejected', ?, ?)`,
      [orderId, reason || 'Tài xế từ chối đơn hàng', req.driver.id]
    );

    res.json({
      success: true,
      message: 'Đã từ chối đơn hàng.',
    });
  } catch (error) {
    next(error);
  }
};

/**
 * PUT /api/orders/:id/status
 * Cập nhật trạng thái đơn theo quy trình: accepted→picked_up→delivering→completed
 */
const updateOrderStatus = async (req, res, next) => {
  const connection = await pool.getConnection();
  try {
    await connection.beginTransaction();

    const orderId = req.params.id;
    const driverId = req.driver.id;
    const { status, note } = req.body;

    // Quy trình trạng thái hợp lệ
    const validTransitions = {
      accepted: ['picked_up', 'cancelled'],
      picked_up: ['delivering'],
      delivering: ['completed', 'cancelled'],
    };

    // Lấy đơn hàng hiện tại
    const [orders] = await connection.query(
      'SELECT id, status, driver_id FROM orders WHERE id = ? FOR UPDATE',
      [orderId]
    );

    if (orders.length === 0) {
      await connection.rollback();
      return res.status(404).json({ success: false, message: 'Không tìm thấy đơn hàng.' });
    }

    const order = orders[0];

    // Kiểm tra quyền sở hữu đơn
    if (order.driver_id !== driverId) {
      await connection.rollback();
      return res.status(403).json({ success: false, message: 'Bạn không có quyền cập nhật đơn này.' });
    }

    // Kiểm tra trạng thái chuyển hợp lệ
    const allowedNextStatuses = validTransitions[order.status] || [];
    if (!allowedNextStatuses.includes(status)) {
      await connection.rollback();
      return res.status(400).json({
        success: false,
        message: `Không thể chuyển từ "${order.status}" sang "${status}".`,
      });
    }

    // Xác định cột thời gian cần cập nhật
    const timeColumns = {
      picked_up: 'picked_up_at',
      delivering: 'delivering_at',
      completed: 'completed_at',
      cancelled: 'cancelled_at',
    };

    const timeColumn = timeColumns[status];
    const setClause = timeColumn
      ? `status = ?, ${timeColumn} = NOW(), updated_at = NOW()`
      : `status = ?, updated_at = NOW()`;

    await connection.query(
      `UPDATE orders SET ${setClause} WHERE id = ?`,
      [status, orderId]
    );

    // Ghi lịch sử
    const statusMessages = {
      picked_up: 'Tài xế đã lấy hàng từ nhà hàng',
      delivering: 'Tài xế đang giao hàng đến khách',
      completed: 'Giao hàng thành công',
      cancelled: 'Đơn hàng đã bị hủy',
    };

    await connection.query(
      `INSERT INTO order_history (order_id, status, note, created_by) VALUES (?, ?, ?, ?)`,
      [orderId, status, note || statusMessages[status], driverId]
    );

    // Tạo thông báo
    if (status === 'completed') {
      // Lấy thông tin phí giao để cập nhật thu nhập
      const [orderInfo] = await connection.query(
        'SELECT delivery_fee FROM orders WHERE id = ?',
        [orderId]
      );

      await connection.query(
        `INSERT INTO earnings (driver_id, order_id, amount, type, earned_at) 
         VALUES (?, ?, ?, 'delivery_fee', NOW())`,
        [driverId, orderId, orderInfo[0].delivery_fee]
      );

      // Cập nhật tổng số đơn của tài xế
      await connection.query(
        'UPDATE drivers SET total_deliveries = total_deliveries + 1 WHERE id = ?',
        [driverId]
      );

      await connection.query(
        `INSERT INTO notifications (driver_id, title, message, type, order_id) 
         VALUES (?, 'Giao hàng thành công 🎉', 'Bạn vừa hoàn thành giao hàng. Thu nhập đã được cộng!', 'order_completed', ?)`,
        [driverId, orderId]
      );
    }

    await connection.commit();

    res.json({
      success: true,
      message: statusMessages[status] || 'Cập nhật trạng thái thành công.',
      data: { order_id: orderId, new_status: status },
    });
  } catch (error) {
    await connection.rollback();
    next(error);
  } finally {
    connection.release();
  }
};

/**
 * POST /api/orders/:id/arrived
 * Tài xế báo "Đã đến quán". Đơn phải là của tài xế và đang ở trạng thái accepted.
 */
const arriveAtRestaurant = async (req, res, next) => {
  const connection = await pool.getConnection();
  try {
    await connection.beginTransaction();

    const orderId = req.params.id;
    const driverId = req.driver.id;

    const [orders] = await connection.query(
      'SELECT id, status, driver_id, arrived_at FROM orders WHERE id = ? FOR UPDATE',
      [orderId]
    );

    if (orders.length === 0) {
      await connection.rollback();
      return res.status(404).json({ success: false, message: 'Không tìm thấy đơn hàng.' });
    }

    const order = orders[0];

    if (order.driver_id !== driverId) {
      await connection.rollback();
      return res.status(403).json({ success: false, message: 'Bạn không phải tài xế của đơn này.' });
    }

    if (order.status !== 'accepted') {
      await connection.rollback();
      return res.status(400).json({
        success: false,
        message: 'Chỉ báo "Đã đến quán" khi đơn đang ở bước đi lấy hàng.',
      });
    }

    // Bấm lại lần nữa thì không ghi trùng lịch sử
    if (order.arrived_at) {
      await connection.rollback();
      return res.json({
        success: true,
        message: 'Bạn đã báo đến quán trước đó.',
        data: { order_id: order.id, arrived_at: order.arrived_at },
      });
    }

    await connection.query(
      'UPDATE orders SET arrived_at = NOW(), updated_at = NOW() WHERE id = ?',
      [orderId]
    );

    await connection.query(
      `INSERT INTO order_history (order_id, status, note, created_by)
       VALUES (?, 'arrived', 'Tài xế đã đến quán, đang chờ lấy món', ?)`,
      [orderId, driverId]
    );

    await connection.commit();

    res.json({
      success: true,
      message: 'Đã báo đến quán. Chờ quán làm xong, kiểm tra đủ món rồi chụp ảnh xác nhận.',
      data: { order_id: order.id },
    });
  } catch (error) {
    await connection.rollback();
    next(error);
  } finally {
    connection.release();
  }
};

/**
 * POST /api/orders/:id/pickup   (multipart/form-data, field "photo" bắt buộc)
 * Tài xế chụp ảnh món ăn và xác nhận đã nhận đủ món.
 * Đơn chuyển thẳng sang "delivering" và trả về toạ độ khách để app mở chỉ đường.
 */
const confirmPickup = async (req, res, next) => {
  if (!req.file) {
    return res.status(400).json({
      success: false,
      message: 'Vui lòng chụp ảnh món ăn trước khi xác nhận.',
    });
  }

  const connection = await pool.getConnection();
  try {
    await connection.beginTransaction();

    const orderId = req.params.id;
    const driverId = req.driver.id;
    const note = typeof req.body.note === 'string' ? req.body.note.trim() : '';

    const [orders] = await connection.query(
      `SELECT id, status, driver_id, arrived_at,
              delivery_address, delivery_lat, delivery_lng
       FROM orders WHERE id = ? FOR UPDATE`,
      [orderId]
    );

    if (orders.length === 0) {
      await connection.rollback();
      removeUploadedFile(req.file);
      return res.status(404).json({ success: false, message: 'Không tìm thấy đơn hàng.' });
    }

    const order = orders[0];

    if (order.driver_id !== driverId) {
      await connection.rollback();
      removeUploadedFile(req.file);
      return res.status(403).json({ success: false, message: 'Bạn không phải tài xế của đơn này.' });
    }

    if (order.status !== 'accepted') {
      await connection.rollback();
      removeUploadedFile(req.file);
      return res.status(400).json({ success: false, message: 'Đơn hàng không còn ở bước lấy món.' });
    }

    if (!order.arrived_at) {
      await connection.rollback();
      removeUploadedFile(req.file);
      return res.status(400).json({
        success: false,
        message: 'Bạn cần bấm "Đã đến quán" trước khi xác nhận lấy món.',
      });
    }

    const photoUrl = `/uploads/${req.file.filename}`;

    await connection.query(
      `UPDATE orders SET
         status = 'delivering', pickup_photo_url = ?,
         picked_up_at = NOW(), delivering_at = NOW(), updated_at = NOW()
       WHERE id = ?`,
      [photoUrl, orderId]
    );

    const pickupNote = note
      ? `Đã nhận đủ món (có ảnh xác nhận). ${note}`
      : 'Đã nhận đủ món (có ảnh xác nhận)';

    await connection.query(
      `INSERT INTO order_history (order_id, status, note, created_by) VALUES
         (?, 'picked_up', ?, ?),
         (?, 'delivering', 'Đang giao hàng đến khách', ?)`,
      [orderId, pickupNote, driverId, orderId, driverId]
    );

    await connection.commit();

    res.json({
      success: true,
      message: 'Đã xác nhận đủ món. Bắt đầu giao hàng!',
      data: {
        order_id: order.id,
        new_status: 'delivering',
        pickup_photo_url: photoUrl,
        delivery_address: order.delivery_address,
        delivery_lat: order.delivery_lat,
        delivery_lng: order.delivery_lng,
      },
    });
  } catch (error) {
    await connection.rollback();
    removeUploadedFile(req.file);
    next(error);
  } finally {
    connection.release();
  }
};

module.exports = {
  getAvailableOrders,
  getMyActiveOrders,
  getOrderHistory,
  getOrderById,
  acceptOrder,
  rejectOrder,
  updateOrderStatus,
  arriveAtRestaurant,
  confirmPickup,
};
