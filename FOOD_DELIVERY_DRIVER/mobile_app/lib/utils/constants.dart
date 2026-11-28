// ============================================================
// lib/utils/constants.dart - Hằng số toàn ứng dụng
// ============================================================
class AppConstants {
  // ===== API =====
  // Thay IP máy tính của bạn khi chạy trên thiết bị thật
  // Dùng 10.0.2.2 khi chạy trên Android Emulator
  static const String baseUrl = 'http://10.0.2.2:3000/api';
  // static const String baseUrl = 'http://192.168.1.x:3000/api'; // WiFi thật

  // ===== GOOGLE MAPS API KEY =====
  // Điền API key của bạn vào đây
  static const String googleMapsApiKey = 'YOUR_GOOGLE_MAPS_API_KEY';

  // ===== SHARED PREFERENCES KEYS =====
  static const String tokenKey = 'auth_token';
  static const String driverKey = 'driver_data';

  // ===== MÀUSẮC THEME =====
  static const int primaryColor = 0xFFFF6B35;      // Cam chủ đạo
  static const int secondaryColor = 0xFF1A237E;    // Xanh đậm
  static const int accentColor = 0xFFFFF3E0;       // Cam nhạt
  static const int successColor = 0xFF4CAF50;      // Xanh lá
  static const int errorColor = 0xFFF44336;        // Đỏ
  static const int warningColor = 0xFFFF9800;      // Vàng cam
  static const int backgroundColor = 0xFFF5F5F5;  // Nền xám nhạt

  // ===== PADDING =====
  static const double paddingSmall = 8.0;
  static const double paddingMedium = 16.0;
  static const double paddingLarge = 24.0;

  // ===== BORDER RADIUS =====
  static const double radiusSmall = 8.0;
  static const double radiusMedium = 12.0;
  static const double radiusLarge = 20.0;
}

// ===== TRẠNG THÁI ĐƠN HÀNG =====
class OrderStatus {
  static const String pending = 'pending';
  static const String accepted = 'accepted';
  static const String pickedUp = 'picked_up';
  static const String delivering = 'delivering';
  static const String completed = 'completed';
  static const String cancelled = 'cancelled';

  static String toVietnamese(String status) {
    switch (status) {
      case pending: return 'Chờ nhận';
      case accepted: return 'Đã nhận';
      case pickedUp: return 'Đã lấy hàng';
      case delivering: return 'Đang giao';
      case completed: return 'Hoàn thành';
      case cancelled: return 'Đã hủy';
      default: return status;
    }
  }
}
