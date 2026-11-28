// ============================================================
// routes/orders.js
// ============================================================
const express = require('express');
const router = express.Router();
const {
  getAvailableOrders,
  getMyActiveOrders,
  getOrderHistory,
  getOrderById,
  acceptOrder,
  rejectOrder,
  updateOrderStatus,
  arriveAtRestaurant,
  confirmPickup,
} = require('../controllers/orderController');
const { authenticateToken } = require('../middleware/auth');
const upload = require('../middleware/upload');

router.use(authenticateToken);

router.get('/available', getAvailableOrders);
router.get('/my-orders', getMyActiveOrders);
router.get('/history', getOrderHistory);
router.get('/:id', getOrderById);
router.post('/:id/accept', acceptOrder);
router.post('/:id/reject', rejectOrder);
router.put('/:id/status', updateOrderStatus);
router.post('/:id/arrived', arriveAtRestaurant);                    // Tài xế đã đến quán
router.post('/:id/pickup', upload.single('photo'), confirmPickup);  // Chụp ảnh món + xác nhận đủ món

module.exports = router;
