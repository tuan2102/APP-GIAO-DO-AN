// ============================================================
// lib/models/order_model.dart
// ============================================================
class OrderModel {
  final int id;
  final String orderCode;
  final String status;
  final String customerName;
  final String customerPhone;
  final String pickupAddress;
  final String deliveryAddress;
  final double? pickupLat;
  final double? pickupLng;
  final double? deliveryLat;
  final double? deliveryLng;
  final double subtotal;
  final double deliveryFee;
  final double totalAmount;
  final String? note;
  final String? restaurantName;
  final String? restaurantPhone;
  final String? restaurantAddress;
  final double? restaurantLat;
  final double? restaurantLng;
  final String? createdAt;
  final String? acceptedAt;
  final String? pickedUpAt;
  final String? deliveringAt;
  final String? completedAt;
  final int? restaurantId;

  OrderModel({
    required this.id,
    required this.orderCode,
    required this.status,
    required this.customerName,
    required this.customerPhone,
    required this.pickupAddress,
    required this.deliveryAddress,
    this.pickupLat,
    this.pickupLng,
    this.deliveryLat,
    this.deliveryLng,
    required this.subtotal,
    required this.deliveryFee,
    required this.totalAmount,
    this.note,
    this.restaurantName,
    this.restaurantPhone,
    this.restaurantAddress,
    this.restaurantLat,
    this.restaurantLng,
    this.createdAt,
    this.acceptedAt,
    this.pickedUpAt,
    this.deliveringAt,
    this.completedAt,
    this.restaurantId,
  });

  factory OrderModel.fromJson(Map<String, dynamic> json) {
    return OrderModel(
      id: json['id'] ?? 0,
      orderCode: json['order_code'] ?? '',
      status: json['status'] ?? 'pending',
      customerName: json['customer_name'] ?? '',
      customerPhone: json['customer_phone'] ?? '',
      pickupAddress: json['pickup_address'] ?? '',
      deliveryAddress: json['delivery_address'] ?? '',
      pickupLat: double.tryParse(json['pickup_lat']?.toString() ?? ''),
      pickupLng: double.tryParse(json['pickup_lng']?.toString() ?? ''),
      deliveryLat: double.tryParse(json['delivery_lat']?.toString() ?? ''),
      deliveryLng: double.tryParse(json['delivery_lng']?.toString() ?? ''),
      subtotal: double.tryParse(json['subtotal']?.toString() ?? '0') ?? 0,
      deliveryFee: double.tryParse(json['delivery_fee']?.toString() ?? '0') ?? 0,
      totalAmount: double.tryParse(json['total_amount']?.toString() ?? '0') ?? 0,
      note: json['note'],
      restaurantName: json['restaurant_name'],
      restaurantPhone: json['restaurant_phone'],
      restaurantAddress: json['restaurant_address'],
      restaurantLat: double.tryParse(json['restaurant_lat']?.toString() ?? ''),
      restaurantLng: double.tryParse(json['restaurant_lng']?.toString() ?? ''),
      createdAt: json['created_at']?.toString(),
      acceptedAt: json['accepted_at']?.toString(),
      pickedUpAt: json['picked_up_at']?.toString(),
      deliveringAt: json['delivering_at']?.toString(),
      completedAt: json['completed_at']?.toString(),
      restaurantId: json['restaurant_id'],
    );
  }

  Map<String, dynamic> toJson() => {
    'id': id,
    'order_code': orderCode,
    'status': status,
    'customer_name': customerName,
    'customer_phone': customerPhone,
    'pickup_address': pickupAddress,
    'delivery_address': deliveryAddress,
    'subtotal': subtotal,
    'delivery_fee': deliveryFee,
    'total_amount': totalAmount,
    'note': note,
    'restaurant_name': restaurantName,
  };
}

class ChatMessage {
  final int? id;
  final String role; // 'user' hoặc 'assistant'
  final String content;
  final String? createdAt;
  final String? sessionId;

  ChatMessage({
    this.id,
    required this.role,
    required this.content,
    this.createdAt,
    this.sessionId,
  });

  factory ChatMessage.fromJson(Map<String, dynamic> json) {
    return ChatMessage(
      id: json['id'],
      role: json['role'] ?? 'user',
      content: json['content'] ?? '',
      createdAt: json['created_at']?.toString(),
      sessionId: json['session_id'],
    );
  }

  bool get isUser => role == 'user';
}

class NotificationModel {
  final int id;
  final String title;
  final String message;
  final String? type;
  final int? orderId;
  final bool isRead;
  final String? createdAt;

  NotificationModel({
    required this.id,
    required this.title,
    required this.message,
    this.type,
    this.orderId,
    required this.isRead,
    this.createdAt,
  });

  factory NotificationModel.fromJson(Map<String, dynamic> json) {
    return NotificationModel(
      id: json['id'] ?? 0,
      title: json['title'] ?? '',
      message: json['message'] ?? '',
      type: json['type'],
      orderId: json['order_id'],
      isRead: (json['is_read'] == 1 || json['is_read'] == true),
      createdAt: json['created_at']?.toString(),
    );
  }
}

class EarningsSummary {
  final int orders;
  final double total;

  EarningsSummary({required this.orders, required this.total});

  factory EarningsSummary.fromJson(Map<String, dynamic> json) {
    return EarningsSummary(
      orders: json['orders'] ?? 0,
      total: double.tryParse(json['total']?.toString() ?? '0') ?? 0,
    );
  }
}

class DailyEarning {
  final String date;
  final int orders;
  final double total;

  DailyEarning({required this.date, required this.orders, required this.total});

  factory DailyEarning.fromJson(Map<String, dynamic> json) {
    return DailyEarning(
      date: json['date'] ?? '',
      orders: json['orders'] ?? 0,
      total: double.tryParse(json['total']?.toString() ?? '0') ?? 0,
    );
  }
}
