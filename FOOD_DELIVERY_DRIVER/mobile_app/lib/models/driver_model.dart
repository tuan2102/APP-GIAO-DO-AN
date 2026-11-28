// ============================================================
// lib/models/driver_model.dart
// ============================================================
class DriverModel {
  final int id;
  final String fullName;
  final String phone;
  final String? email;
  final String? avatarUrl;
  final String vehicleType;
  final String? licensePlate;
  final String status;
  final bool isOnline;
  final double rating;
  final int totalDeliveries;
  final String? createdAt;
  final String? lastLogin;

  DriverModel({
    required this.id,
    required this.fullName,
    required this.phone,
    this.email,
    this.avatarUrl,
    this.vehicleType = 'motorbike',
    this.licensePlate,
    this.status = 'active',
    this.isOnline = false,
    this.rating = 5.0,
    this.totalDeliveries = 0,
    this.createdAt,
    this.lastLogin,
  });

  factory DriverModel.fromJson(Map<String, dynamic> json) {
    return DriverModel(
      id: json['id'] ?? 0,
      fullName: json['full_name'] ?? '',
      phone: json['phone'] ?? '',
      email: json['email'],
      avatarUrl: json['avatar_url'],
      vehicleType: json['vehicle_type'] ?? 'motorbike',
      licensePlate: json['license_plate'],
      status: json['status'] ?? 'active',
      isOnline: (json['is_online'] == 1 || json['is_online'] == true),
      rating: double.tryParse(json['rating']?.toString() ?? '5.0') ?? 5.0,
      totalDeliveries: json['total_deliveries'] ?? 0,
      createdAt: json['created_at'],
      lastLogin: json['last_login'],
    );
  }

  Map<String, dynamic> toJson() => {
    'id': id,
    'full_name': fullName,
    'phone': phone,
    'email': email,
    'avatar_url': avatarUrl,
    'vehicle_type': vehicleType,
    'license_plate': licensePlate,
    'status': status,
    'is_online': isOnline ? 1 : 0,
    'rating': rating,
    'total_deliveries': totalDeliveries,
    'created_at': createdAt,
    'last_login': lastLogin,
  };

  DriverModel copyWith({
    bool? isOnline,
    String? avatarUrl,
    String? fullName,
    String? email,
  }) {
    return DriverModel(
      id: id,
      fullName: fullName ?? this.fullName,
      phone: phone,
      email: email ?? this.email,
      avatarUrl: avatarUrl ?? this.avatarUrl,
      vehicleType: vehicleType,
      licensePlate: licensePlate,
      status: status,
      isOnline: isOnline ?? this.isOnline,
      rating: rating,
      totalDeliveries: totalDeliveries,
      createdAt: createdAt,
      lastLogin: lastLogin,
    );
  }
}
