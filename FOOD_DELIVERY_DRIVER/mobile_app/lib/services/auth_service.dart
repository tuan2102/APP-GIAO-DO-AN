// ============================================================
// lib/services/auth_service.dart - Quản lý đăng nhập/đăng xuất
// ============================================================
import 'dart:convert';
import 'package:shared_preferences/shared_preferences.dart';
import '../models/driver_model.dart';
import '../utils/constants.dart';
import 'api_service.dart';

class AuthService {
  static DriverModel? _currentDriver;

  static DriverModel? get currentDriver => _currentDriver;

  /// Đăng nhập
  static Future<DriverModel> login(String phone, String password) async {
    final response = await ApiService.login(phone, password);
    final data = response['data'];
    final token = data['token'] as String;
    final driver = DriverModel.fromJson(data['driver']);

    await _saveSession(token, driver);
    _currentDriver = driver;
    return driver;
  }

  /// Đăng ký
  static Future<DriverModel> register(Map<String, dynamic> data) async {
    final response = await ApiService.register(data);
    final resData = response['data'];
    final token = resData['token'] as String;
    final driver = DriverModel.fromJson(resData['driver']);

    await _saveSession(token, driver);
    _currentDriver = driver;
    return driver;
  }

  /// Lưu token và thông tin driver
  static Future<void> _saveSession(String token, DriverModel driver) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(AppConstants.tokenKey, token);
    await prefs.setString(AppConstants.driverKey, jsonEncode(driver.toJson()));
  }

  /// Kiểm tra đã đăng nhập chưa
  static Future<bool> isLoggedIn() async {
    final prefs = await SharedPreferences.getInstance();
    final token = prefs.getString(AppConstants.tokenKey);
    if (token == null || token.isEmpty) return false;

    // Load driver data
    final driverStr = prefs.getString(AppConstants.driverKey);
    if (driverStr != null) {
      _currentDriver = DriverModel.fromJson(jsonDecode(driverStr));
    }
    return true;
  }

  /// Cập nhật thông tin driver trong cache
  static Future<void> updateDriverCache(DriverModel driver) async {
    _currentDriver = driver;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(AppConstants.driverKey, jsonEncode(driver.toJson()));
  }

  /// Đăng xuất
  static Future<void> logout() async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.remove(AppConstants.tokenKey);
    await prefs.remove(AppConstants.driverKey);
    _currentDriver = null;
  }
}
