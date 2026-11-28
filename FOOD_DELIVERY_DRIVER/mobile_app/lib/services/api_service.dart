// ============================================================
// lib/services/api_service.dart - Gọi API Backend
// ============================================================
import 'dart:convert';
import 'package:http/http.dart' as http;
import 'package:shared_preferences/shared_preferences.dart';
import '../utils/constants.dart';

class ApiService {
  static String get baseUrl => AppConstants.baseUrl;

  /// Lấy token từ SharedPreferences
  static Future<String?> getToken() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString(AppConstants.tokenKey);
  }

  /// Headers mặc định có Auth token
  static Future<Map<String, String>> _getHeaders({bool withAuth = true}) async {
    final headers = {'Content-Type': 'application/json'};
    if (withAuth) {
      final token = await getToken();
      if (token != null) {
        headers['Authorization'] = 'Bearer $token';
      }
    }
    return headers;
  }

  /// Xử lý response từ API
  static Map<String, dynamic> _handleResponse(http.Response response) {
    final body = jsonDecode(utf8.decode(response.bodyBytes));
    if (response.statusCode >= 200 && response.statusCode < 300) {
      return body;
    } else {
      throw ApiException(
        message: body['message'] ?? 'Lỗi không xác định',
        statusCode: response.statusCode,
      );
    }
  }

  // ===== AUTH =====

  static Future<Map<String, dynamic>> register(Map<String, dynamic> data) async {
    final response = await http.post(
      Uri.parse('$baseUrl/auth/register'),
      headers: await _getHeaders(withAuth: false),
      body: jsonEncode(data),
    );
    return _handleResponse(response);
  }

  static Future<Map<String, dynamic>> login(String phone, String password) async {
    final response = await http.post(
      Uri.parse('$baseUrl/auth/login'),
      headers: await _getHeaders(withAuth: false),
      body: jsonEncode({'phone': phone, 'password': password}),
    );
    return _handleResponse(response);
  }

  // ===== DRIVER =====

  static Future<Map<String, dynamic>> getDashboard() async {
    final response = await http.get(
      Uri.parse('$baseUrl/driver/dashboard'),
      headers: await _getHeaders(),
    );
    return _handleResponse(response);
  }

  static Future<Map<String, dynamic>> getProfile() async {
    final response = await http.get(
      Uri.parse('$baseUrl/driver/profile'),
      headers: await _getHeaders(),
    );
    return _handleResponse(response);
  }

  static Future<Map<String, dynamic>> updateProfile(Map<String, dynamic> data) async {
    final response = await http.put(
      Uri.parse('$baseUrl/driver/profile'),
      headers: await _getHeaders(),
      body: jsonEncode(data),
    );
    return _handleResponse(response);
  }

  static Future<Map<String, dynamic>> toggleOnlineStatus(bool isOnline) async {
    final response = await http.put(
      Uri.parse('$baseUrl/driver/online-status'),
      headers: await _getHeaders(),
      body: jsonEncode({'is_online': isOnline}),
    );
    return _handleResponse(response);
  }

  // ===== ORDERS =====

  static Future<Map<String, dynamic>> getAvailableOrders() async {
    final response = await http.get(
      Uri.parse('$baseUrl/orders/available'),
      headers: await _getHeaders(),
    );
    return _handleResponse(response);
  }

  static Future<Map<String, dynamic>> getMyActiveOrders() async {
    final response = await http.get(
      Uri.parse('$baseUrl/orders/my-orders'),
      headers: await _getHeaders(),
    );
    return _handleResponse(response);
  }

  static Future<Map<String, dynamic>> getOrderHistory({int page = 1}) async {
    final response = await http.get(
      Uri.parse('$baseUrl/orders/history?page=$page&limit=20'),
      headers: await _getHeaders(),
    );
    return _handleResponse(response);
  }

  static Future<Map<String, dynamic>> getOrderById(int id) async {
    final response = await http.get(
      Uri.parse('$baseUrl/orders/$id'),
      headers: await _getHeaders(),
    );
    return _handleResponse(response);
  }

  static Future<Map<String, dynamic>> acceptOrder(int orderId) async {
    final response = await http.post(
      Uri.parse('$baseUrl/orders/$orderId/accept'),
      headers: await _getHeaders(),
    );
    return _handleResponse(response);
  }

  static Future<Map<String, dynamic>> rejectOrder(int orderId, {String? reason}) async {
    final response = await http.post(
      Uri.parse('$baseUrl/orders/$orderId/reject'),
      headers: await _getHeaders(),
      body: jsonEncode({'reason': reason ?? 'Tài xế từ chối'}),
    );
    return _handleResponse(response);
  }

  static Future<Map<String, dynamic>> updateOrderStatus(int orderId, String status, {String? note}) async {
    final response = await http.put(
      Uri.parse('$baseUrl/orders/$orderId/status'),
      headers: await _getHeaders(),
      body: jsonEncode({'status': status, 'note': note}),
    );
    return _handleResponse(response);
  }

  // ===== EARNINGS =====

  static Future<Map<String, dynamic>> getEarningsSummary() async {
    final response = await http.get(
      Uri.parse('$baseUrl/earnings/summary'),
      headers: await _getHeaders(),
    );
    return _handleResponse(response);
  }

  static Future<Map<String, dynamic>> getDailyChart() async {
    final response = await http.get(
      Uri.parse('$baseUrl/earnings/daily-chart'),
      headers: await _getHeaders(),
    );
    return _handleResponse(response);
  }

  static Future<Map<String, dynamic>> getEarningsHistory({int page = 1}) async {
    final response = await http.get(
      Uri.parse('$baseUrl/earnings/history?page=$page'),
      headers: await _getHeaders(),
    );
    return _handleResponse(response);
  }

  // ===== NOTIFICATIONS =====

  static Future<Map<String, dynamic>> getNotifications() async {
    final response = await http.get(
      Uri.parse('$baseUrl/notifications'),
      headers: await _getHeaders(),
    );
    return _handleResponse(response);
  }

  static Future<Map<String, dynamic>> markNotificationRead(int id) async {
    final response = await http.put(
      Uri.parse('$baseUrl/notifications/$id/read'),
      headers: await _getHeaders(),
    );
    return _handleResponse(response);
  }

  static Future<Map<String, dynamic>> markAllNotificationsRead() async {
    final response = await http.put(
      Uri.parse('$baseUrl/notifications/read-all'),
      headers: await _getHeaders(),
    );
    return _handleResponse(response);
  }

  // ===== CHAT =====

  static Future<Map<String, dynamic>> sendChatMessage(String message, {String? sessionId}) async {
    final response = await http.post(
      Uri.parse('$baseUrl/chat/message'),
      headers: await _getHeaders(),
      body: jsonEncode({'message': message, 'session_id': sessionId}),
    );
    return _handleResponse(response);
  }

  static Future<Map<String, dynamic>> getChatHistory({String? sessionId}) async {
    final url = sessionId != null
        ? '$baseUrl/chat/history?session_id=$sessionId'
        : '$baseUrl/chat/history';
    final response = await http.get(
      Uri.parse(url),
      headers: await _getHeaders(),
    );
    return _handleResponse(response);
  }

  static Future<Map<String, dynamic>> clearChatHistory({String? sessionId}) async {
    final url = sessionId != null
        ? '$baseUrl/chat/history?session_id=$sessionId'
        : '$baseUrl/chat/history';
    final response = await http.delete(
      Uri.parse(url),
      headers: await _getHeaders(),
    );
    return _handleResponse(response);
  }
}

/// Custom exception cho API errors
class ApiException implements Exception {
  final String message;
  final int statusCode;

  ApiException({required this.message, required this.statusCode});

  @override
  String toString() => 'ApiException($statusCode): $message';
}
