// ============================================================
// controllers/earningsController.js - Thống kê thu nhập
// ============================================================
const { pool } = require('../config/database');

/**
 * GET /api/earnings/summary
 * Thống kê thu nhập tổng hợp (ngày/tuần/tháng)
 */
const getEarningsSummary = async (req, res, next) => {
  try {
    const driverId = req.driver.id;

    // Thu nhập hôm nay
    const [today] = await pool.query(
      `SELECT 
         COUNT(*) as orders_count,
         COALESCE(SUM(amount), 0) as total
       FROM earnings 
       WHERE driver_id = ? AND DATE(earned_at) = CURDATE()`,
      [driverId]
    );

    // Thu nhập tuần này (thứ 2 đến CN)
    const [thisWeek] = await pool.query(
      `SELECT 
         COUNT(*) as orders_count,
         COALESCE(SUM(amount), 0) as total
       FROM earnings 
       WHERE driver_id = ? 
         AND YEARWEEK(earned_at, 1) = YEARWEEK(CURDATE(), 1)`,
      [driverId]
    );

    // Thu nhập tháng này
    const [thisMonth] = await pool.query(
      `SELECT 
         COUNT(*) as orders_count,
         COALESCE(SUM(amount), 0) as total
       FROM earnings 
       WHERE driver_id = ? 
         AND MONTH(earned_at) = MONTH(CURDATE()) 
         AND YEAR(earned_at) = YEAR(CURDATE())`,
      [driverId]
    );

    // Tổng tất cả
    const [allTime] = await pool.query(
      `SELECT 
         COUNT(*) as orders_count,
         COALESCE(SUM(amount), 0) as total
       FROM earnings WHERE driver_id = ?`,
      [driverId]
    );

    res.json({
      success: true,
      data: {
        today: {
          orders: today[0].orders_count,
          total: parseFloat(today[0].total),
        },
        this_week: {
          orders: thisWeek[0].orders_count,
          total: parseFloat(thisWeek[0].total),
        },
        this_month: {
          orders: thisMonth[0].orders_count,
          total: parseFloat(thisMonth[0].total),
        },
        all_time: {
          orders: allTime[0].orders_count,
          total: parseFloat(allTime[0].total),
        },
      },
    });
  } catch (error) {
    next(error);
  }
};

/**
 * GET /api/earnings/daily-chart
 * Dữ liệu biểu đồ thu nhập 7 ngày gần nhất
 */
const getDailyChart = async (req, res, next) => {
  try {
    const driverId = req.driver.id;

    const [rows] = await pool.query(
      `SELECT 
         DATE_FORMAT(earned_at, '%Y-%m-%d') as date,
         COUNT(*) as orders,
         COALESCE(SUM(amount), 0) as total
       FROM earnings 
       WHERE driver_id = ? AND earned_at >= DATE_SUB(CURDATE(), INTERVAL 6 DAY)
       GROUP BY DATE_FORMAT(earned_at, '%Y-%m-%d')
       ORDER BY date ASC`,
      [driverId]
    );

    // Điền ngày bị thiếu với giá trị 0 (tính theo giờ Việt Nam, không dùng UTC)
    const result = [];
    for (let i = 6; i >= 0; i--) {
      const date = new Date(Date.now() + 7 * 3600 * 1000);
      date.setUTCDate(date.getUTCDate() - i);
      const dateStr = date.toISOString().split('T')[0];
      const found = rows.find((r) => r.date === dateStr);
      result.push({
        date: dateStr,
        orders: found ? parseInt(found.orders) : 0,
        total: found ? parseFloat(found.total) : 0,
      });
    }

    res.json({ success: true, data: { chart: result } });
  } catch (error) {
    next(error);
  }
};

/**
 * GET /api/earnings/history
 * Lịch sử thu nhập chi tiết
 */
const getEarningsHistory = async (req, res, next) => {
  try {
    const driverId = req.driver.id;
    const page = parseInt(req.query.page) || 1;
    const limit = parseInt(req.query.limit) || 20;
    const offset = (page - 1) * limit;

    const [rows] = await pool.query(
      `SELECT e.id, e.amount, e.type, e.earned_at,
              o.order_code, o.delivery_address, o.customer_name
       FROM earnings e
       LEFT JOIN orders o ON e.order_id = o.id
       WHERE e.driver_id = ?
       ORDER BY e.earned_at DESC
       LIMIT ? OFFSET ?`,
      [driverId, limit, offset]
    );

    const [countResult] = await pool.query(
      'SELECT COUNT(*) as total FROM earnings WHERE driver_id = ?',
      [driverId]
    );

    res.json({
      success: true,
      data: {
        earnings: rows,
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

module.exports = { getEarningsSummary, getDailyChart, getEarningsHistory };
