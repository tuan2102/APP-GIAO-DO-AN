// ============================================================
// routes/auth.js
// ============================================================
const express = require('express');
const router = express.Router();
const { body } = require('express-validator');
const { register, login, logout, getMe } = require('../controllers/authController');
const { authenticateToken } = require('../middleware/auth');

// Validation rules
const registerValidation = [
  body('full_name').trim().notEmpty().withMessage('Họ tên không được để trống')
    .isLength({ min: 2, max: 100 }).withMessage('Họ tên từ 2 đến 100 ký tự'),
  body('phone').trim().notEmpty().withMessage('Số điện thoại không được để trống')
    .matches(/^(0|\+84)[0-9]{9}$/).withMessage('Số điện thoại không hợp lệ'),
  body('password').notEmpty().withMessage('Mật khẩu không được để trống')
    .isLength({ min: 6 }).withMessage('Mật khẩu tối thiểu 6 ký tự'),
  body('email').optional().isEmail().withMessage('Email không hợp lệ'),
];

const loginValidation = [
  body('phone').trim().notEmpty().withMessage('Số điện thoại không được để trống'),
  body('password').notEmpty().withMessage('Mật khẩu không được để trống'),
];

router.post('/register', registerValidation, register);
router.post('/login', loginValidation, login);
router.post('/logout', authenticateToken, logout);
router.get('/me', authenticateToken, getMe);

module.exports = router;
