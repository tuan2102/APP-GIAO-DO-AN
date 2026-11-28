// ============================================================
// lib/utils/helpers.dart - Hàm tiện ích
// ============================================================
import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import 'constants.dart';

class AppHelpers {
  /// Format tiền VND: 150000 → "150.000đ"
  static String formatCurrency(dynamic amount) {
    if (amount == null) return '0đ';
    final num value = num.tryParse(amount.toString()) ?? 0;
    final formatter = NumberFormat('#,###', 'vi_VN');
    return '${formatter.format(value)}đ';
  }

  /// Format ngày giờ: "2024-01-15T10:30:00" → "15/01/2024 10:30"
  static String formatDateTime(String? dateString) {
    if (dateString == null) return '-';
    try {
      final dt = DateTime.parse(dateString).toLocal();
      return DateFormat('dd/MM/yyyy HH:mm').format(dt);
    } catch (_) {
      return dateString;
    }
  }

  /// Format ngày: "2024-01-15" → "15/01/2024"
  static String formatDate(String? dateString) {
    if (dateString == null) return '-';
    try {
      final dt = DateTime.parse(dateString).toLocal();
      return DateFormat('dd/MM/yyyy').format(dt);
    } catch (_) {
      return dateString;
    }
  }

  /// Màu trạng thái đơn hàng
  static Color getStatusColor(String status) {
    switch (status) {
      case OrderStatus.pending:    return const Color(0xFFFF9800);
      case OrderStatus.accepted:   return const Color(0xFF2196F3);
      case OrderStatus.pickedUp:   return const Color(0xFF9C27B0);
      case OrderStatus.delivering: return const Color(AppConstants.primaryColor);
      case OrderStatus.completed:  return const Color(AppConstants.successColor);
      case OrderStatus.cancelled:  return const Color(AppConstants.errorColor);
      default: return Colors.grey;
    }
  }

  /// Icon trạng thái đơn hàng
  static IconData getStatusIcon(String status) {
    switch (status) {
      case OrderStatus.pending:    return Icons.access_time_rounded;
      case OrderStatus.accepted:   return Icons.check_circle_outline_rounded;
      case OrderStatus.pickedUp:   return Icons.shopping_bag_rounded;
      case OrderStatus.delivering: return Icons.delivery_dining_rounded;
      case OrderStatus.completed:  return Icons.check_circle_rounded;
      case OrderStatus.cancelled:  return Icons.cancel_rounded;
      default: return Icons.info_outline_rounded;
    }
  }

  /// Hiển thị SnackBar thành công
  static void showSuccess(BuildContext context, String message) {
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Row(children: [
          const Icon(Icons.check_circle, color: Colors.white, size: 20),
          const SizedBox(width: 8),
          Expanded(child: Text(message)),
        ]),
        backgroundColor: const Color(AppConstants.successColor),
        duration: const Duration(seconds: 3),
      ),
    );
  }

  /// Hiển thị SnackBar lỗi
  static void showError(BuildContext context, String message) {
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Row(children: [
          const Icon(Icons.error_outline, color: Colors.white, size: 20),
          const SizedBox(width: 8),
          Expanded(child: Text(message)),
        ]),
        backgroundColor: const Color(AppConstants.errorColor),
        duration: const Duration(seconds: 4),
      ),
    );
  }

  /// Hiển thị dialog xác nhận
  static Future<bool> showConfirmDialog(
    BuildContext context, {
    required String title,
    required String message,
    String confirmText = 'Xác nhận',
    String cancelText = 'Hủy',
    Color confirmColor = const Color(AppConstants.primaryColor),
  }) async {
    final result = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(AppConstants.radiusLarge)),
        title: Text(title, style: const TextStyle(fontWeight: FontWeight.bold)),
        content: Text(message),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx, false),
            child: Text(cancelText, style: const TextStyle(color: Colors.grey)),
          ),
          ElevatedButton(
            onPressed: () => Navigator.pop(ctx, true),
            style: ElevatedButton.styleFrom(backgroundColor: confirmColor),
            child: Text(confirmText),
          ),
        ],
      ),
    );
    return result ?? false;
  }

  /// Tính khoảng cách (đơn giản - Haversine)
  static double calculateDistance(double lat1, double lng1, double lat2, double lng2) {
    const double earthRadius = 6371; // km
    final dLat = _toRad(lat2 - lat1);
    final dLng = _toRad(lng2 - lng1);
    final a = (dLat / 2) * (dLat / 2) +
        (dLng / 2) * (dLng / 2) *
        (_toRad(lat1)) * (_toRad(lat2));
    return earthRadius * 2 * (a < 0 ? 0 : a > 1 ? 1 : a);
  }

  static double _toRad(double deg) => deg * 3.141592653589793 / 180;
}
