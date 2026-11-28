// ============================================================
// lib/providers/order_provider.dart
// ============================================================
import 'package:flutter/material.dart';
import '../models/order_model.dart';
import '../services/api_service.dart';

class OrderProvider extends ChangeNotifier {
  List<OrderModel> _availableOrders = [];
  List<OrderModel> _activeOrders = [];
  List<OrderModel> _orderHistory = [];
  bool _isLoading = false;
  String? _errorMessage;

  List<OrderModel> get availableOrders => _availableOrders;
  List<OrderModel> get activeOrders => _activeOrders;
  List<OrderModel> get orderHistory => _orderHistory;
  bool get isLoading => _isLoading;
  String? get errorMessage => _errorMessage;

  Future<void> fetchAvailableOrders() async {
    _isLoading = true;
    notifyListeners();
    try {
      final response = await ApiService.getAvailableOrders();
      final List list = response['data']['orders'] as List;
      _availableOrders = list.map((o) => OrderModel.fromJson(o)).toList();
      _errorMessage = null;
    } on ApiException catch (e) {
      _errorMessage = e.message;
    } catch (e) {
      _errorMessage = 'Lỗi kết nối mạng';
    } finally {
      _isLoading = false;
      notifyListeners();
    }
  }

  Future<void> fetchActiveOrders() async {
    try {
      final response = await ApiService.getMyActiveOrders();
      final List list = response['data']['orders'] as List;
      _activeOrders = list.map((o) => OrderModel.fromJson(o)).toList();
      notifyListeners();
    } catch (_) {}
  }

  Future<void> fetchOrderHistory() async {
    _isLoading = true;
    notifyListeners();
    try {
      final response = await ApiService.getOrderHistory();
      final List list = response['data']['orders'] as List;
      _orderHistory = list.map((o) => OrderModel.fromJson(o)).toList();
    } catch (e) {
      _errorMessage = 'Lỗi tải lịch sử';
    } finally {
      _isLoading = false;
      notifyListeners();
    }
  }

  Future<bool> acceptOrder(int orderId) async {
    try {
      await ApiService.acceptOrder(orderId);
      _availableOrders.removeWhere((o) => o.id == orderId);
      await fetchActiveOrders();
      notifyListeners();
      return true;
    } on ApiException catch (e) {
      _errorMessage = e.message;
      notifyListeners();
      return false;
    } catch (_) {
      _errorMessage = 'Lỗi kết nối';
      notifyListeners();
      return false;
    }
  }

  Future<bool> updateStatus(int orderId, String status, {String? note}) async {
    try {
      await ApiService.updateOrderStatus(orderId, status, note: note);
      await fetchActiveOrders();
      notifyListeners();
      return true;
    } on ApiException catch (e) {
      _errorMessage = e.message;
      notifyListeners();
      return false;
    } catch (_) {
      _errorMessage = 'Lỗi kết nối';
      notifyListeners();
      return false;
    }
  }

  void clearError() {
    _errorMessage = null;
    notifyListeners();
  }
}
