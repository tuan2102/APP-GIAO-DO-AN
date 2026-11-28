// ============================================================
// routes/delivery.js
// ============================================================
const express = require('express');
const router = express.Router();
const { confirmDelivery, getDeliveryDetails } = require('../controllers/deliveryController');
const { authenticateToken } = require('../middleware/auth');
const upload = require('../middleware/upload');

router.use(authenticateToken);

router.post('/:orderId/confirm', upload.single('photo'), confirmDelivery);
router.get('/:orderId/details', getDeliveryDetails);

module.exports = router;
