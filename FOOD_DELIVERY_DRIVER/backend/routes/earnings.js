// ============================================================
// routes/earnings.js
// ============================================================
const express = require('express');
const router = express.Router();
const { getEarningsSummary, getDailyChart, getEarningsHistory } = require('../controllers/earningsController');
const { authenticateToken } = require('../middleware/auth');

router.use(authenticateToken);

router.get('/summary', getEarningsSummary);
router.get('/daily-chart', getDailyChart);
router.get('/history', getEarningsHistory);

module.exports = router;
