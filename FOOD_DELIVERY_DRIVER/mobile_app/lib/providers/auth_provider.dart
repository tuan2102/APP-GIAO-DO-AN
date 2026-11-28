// ============================================================
// lib/providers/auth_provider.dart
// ============================================================
import 'package:flutter/material.dart';
import '../models/driver_model.dart';
import '../services/auth_service.dart';
import '../services/api_service.dart';

class AuthProvider extends ChangeNotifier {
  DriverModel? _driver;
  bool _isLoading = false;
  String? _errorMessage;

  DriverModel? get driver => _driver;
  bool get isLoading => _isLoading;
  String? get errorMessage => _errorMessage;
  bool get isLoggedIn => _driver != null;

  Future<bool> checkLoginStatus() async {
    final loggedIn = await AuthService.isLoggedIn();
    if (loggedIn) {
      _driver = AuthService.currentDriver;
      notifyListeners();
    }
    return loggedIn;
  }

  Future<bool> login(String phone, String password) async {
    _isLoading = true;
    _errorMessage = null;
    notifyListeners();

    try {
      _driver = await AuthService.login(phone, password);
      _isLoading = false;
      notifyListeners();
      return true;
    } on ApiException catch (e) {
      _errorMessage = e.message;
      _isLoading = false;
      notifyListeners();
      return false;
    } catch (e) {
      _errorMessage = 'Lỗi kết nối. Kiểm tra lại mạng.';
      _isLoading = false;
      notifyListeners();
      return false;
    }
  }

  Future<bool> register(Map<String, dynamic> data) async {
    _isLoading = true;
    _errorMessage = null;
    notifyListeners();

    try {
      _driver = await AuthService.register(data);
      _isLoading = false;
      notifyListeners();
      return true;
    } on ApiException catch (e) {
      _errorMessage = e.message;
      _isLoading = false;
      notifyListeners();
      return false;
    } catch (e) {
      _errorMessage = 'Lỗi kết nối. Kiểm tra lại mạng.';
      _isLoading = false;
      notifyListeners();
      return false;
    }
  }

  Future<void> toggleOnlineStatus() async {
    if (_driver == null) return;
    final newStatus = !_driver!.isOnline;
    try {
      await ApiService.toggleOnlineStatus(newStatus);
      _driver = _driver!.copyWith(isOnline: newStatus);
      await AuthService.updateDriverCache(_driver!);
      notifyListeners();
    } catch (e) {
      // Giữ nguyên nếu lỗi
    }
  }

  Future<void> logout() async {
    await AuthService.logout();
    _driver = null;
    notifyListeners();
  }

  void updateDriver(DriverModel driver) {
    _driver = driver;
    AuthService.updateDriverCache(driver);
    notifyListeners();
  }
}
