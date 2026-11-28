// ============================================================
// routes/driver.js
// ============================================================
const express = require('express');
const router = express.Router();
const { body } = require('express-validator');
const {
  getProfile, updateProfile, updateAvatar, toggleOnlineStatus, getDashboard
} = require('../controllers/driverController');
const { authenticateToken } = require('../middleware/auth');
const upload = require('../middleware/upload');

router.use(authenticateToken);

router.get('/profile', getProfile);
router.put('/profile', [
  body('full_name').optional().trim().isLength({ min: 2, max: 100 }),
  body('email').optional().isEmail().withMessage('Email không hợp lệ'),
], updateProfile);
router.put('/avatar', upload.single('avatar'), updateAvatar);
router.put('/online-status', toggleOnlineStatus);
router.get('/dashboard', getDashboard);

module.exports = router;
