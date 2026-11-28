// ============================================================
// lib/screens/orders/order_detail_screen.dart - Chi tiết đơn hàng
// ============================================================
import 'package:flutter/material.dart';
import 'package:url_launcher/url_launcher.dart';
import '../../models/order_model.dart';
import '../../services/api_service.dart';
import '../../utils/constants.dart';
import '../../utils/helpers.dart';
import '../../widgets/common_widgets.dart';
import '../map/map_screen.dart';
import 'delivery_confirm_screen.dart';

class OrderDetailScreen extends StatefulWidget {
  final int orderId;
  const OrderDetailScreen({super.key, required this.orderId});

  @override
  State<OrderDetailScreen> createState() => _OrderDetailScreenState();
}

class _OrderDetailScreenState extends State<OrderDetailScreen> {
  OrderModel? _order;
  List _items = [];
  List _history = [];
  bool _isLoading = true;
  bool _isUpdating = false;

  @override
  void initState() {
    super.initState();
    _loadOrderDetail();
  }

  Future<void> _loadOrderDetail() async {
    setState(() => _isLoading = true);
    try {
      final response = await ApiService.getOrderById(widget.orderId);
      final data = response['data'];
      setState(() {
        _order = OrderModel.fromJson(data['order']);
        _items = data['items'] ?? [];
        _history = data['history'] ?? [];
        _isLoading = false;
      });
    } catch (e) {
      setState(() => _isLoading = false);
      if (mounted) {
        AppHelpers.showError(context, 'Không thể tải đơn hàng');
      }
    }
  }

  Future<void> _updateStatus(String newStatus, String label) async {
    final confirm = await AppHelpers.showConfirmDialog(
      context,
      title: 'Xác nhận',
      message: 'Chuyển sang trạng thái "$label"?',
    );
    if (!confirm) return;

    setState(() => _isUpdating = true);
    try {
      await ApiService.updateOrderStatus(widget.orderId, newStatus);
      await _loadOrderDetail();
      if (mounted) AppHelpers.showSuccess(context, '$label thành công!');
    } on ApiException catch (e) {
      if (mounted) AppHelpers.showError(context, e.message);
    } finally {
      if (mounted) setState(() => _isUpdating = false);
    }
  }

  Future<void> _callPhone(String phone) async {
    final uri = Uri.parse('tel:$phone');
    if (await canLaunchUrl(uri)) {
      await launchUrl(uri);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: Text(_order != null ? '#${_order!.orderCode}' : 'Chi Tiết Đơn'),
        actions: [
          IconButton(
            icon: const Icon(Icons.refresh_rounded),
            onPressed: _loadOrderDetail,
          ),
        ],
      ),
      body: _isLoading
          ? const Center(
              child: CircularProgressIndicator(
                  color: Color(AppConstants.primaryColor)))
          : _order == null
              ? const EmptyState(
                  icon: Icons.error_outline_rounded,
                  title: 'Không tìm thấy đơn hàng')
              : Stack(
                  children: [
                    SingleChildScrollView(
                      padding: const EdgeInsets.all(AppConstants.paddingMedium),
                      child: Column(
                        children: [
                          _buildStatusCard(),
                          const SizedBox(height: 12),
                          _buildRestaurantCard(),
                          const SizedBox(height: 12),
                          _buildCustomerCard(),
                          const SizedBox(height: 12),
                          _buildItemsCard(),
                          const SizedBox(height: 12),
                          _buildPriceCard(),
                          const SizedBox(height: 12),
                          _buildHistoryCard(),
                          const SizedBox(height: 80),
                        ],
                      ),
                    ),
                    if (_isUpdating) const LoadingOverlay(message: 'Đang cập nhật...'),
                  ],
                ),
      bottomNavigationBar: _order != null ? _buildBottomActions() : null,
    );
  }

  Widget _buildStatusCard() {
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        gradient: LinearGradient(
          colors: [
            AppHelpers.getStatusColor(_order!.status),
            AppHelpers.getStatusColor(_order!.status).withOpacity(0.7),
          ],
        ),
        borderRadius: BorderRadius.circular(AppConstants.radiusMedium),
      ),
      child: Row(
        children: [
          Icon(
            AppHelpers.getStatusIcon(_order!.status),
            color: Colors.white,
            size: 32,
          ),
          const SizedBox(width: 16),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  OrderStatus.toVietnamese(_order!.status),
                  style: const TextStyle(
                    color: Colors.white,
                    fontSize: 18,
                    fontWeight: FontWeight.bold,
                  ),
                ),
                Text(
                  'Tạo lúc: ${AppHelpers.formatDateTime(_order!.createdAt)}',
                  style: const TextStyle(color: Colors.white70, fontSize: 12),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildRestaurantCard() {
    return _InfoSection(
      title: '🏪 Nhà hàng',
      children: [
        _InfoRow(label: 'Tên', value: _order!.restaurantName ?? '-'),
        _InfoRow(label: 'SĐT', value: _order!.restaurantPhone ?? '-',
          trailing: IconButton(
            icon: const Icon(Icons.call_rounded, color: Colors.green),
            onPressed: () => _callPhone(_order!.restaurantPhone ?? ''),
          ),
        ),
        _InfoRow(label: 'Địa chỉ', value: _order!.pickupAddress),
        if (_order!.restaurantLat != null && _order!.restaurantLng != null)
          Padding(
            padding: const EdgeInsets.only(top: 8),
            child: OutlinedButton.icon(
              onPressed: () {
                Navigator.push(
                  context,
                  MaterialPageRoute(
                    builder: (_) => MapScreen(order: _order!),
                  ),
                );
              },
              icon: const Icon(Icons.map_rounded),
              label: const Text('Xem trên bản đồ'),
            ),
          ),
      ],
    );
  }

  Widget _buildCustomerCard() {
    return _InfoSection(
      title: '👤 Khách hàng',
      children: [
        _InfoRow(label: 'Tên', value: _order!.customerName),
        _InfoRow(
          label: 'SĐT',
          value: _order!.customerPhone,
          trailing: IconButton(
            icon: const Icon(Icons.call_rounded, color: Colors.green),
            onPressed: () => _callPhone(_order!.customerPhone),
          ),
        ),
        _InfoRow(label: 'Giao đến', value: _order!.deliveryAddress),
        if (_order!.note != null && _order!.note!.isNotEmpty)
          _InfoRow(label: 'Ghi chú', value: _order!.note!),
      ],
    );
  }

  Widget _buildItemsCard() {
    return _InfoSection(
      title: '🍽 Món ăn',
      children: [
        ..._items.map((item) => Padding(
          padding: const EdgeInsets.symmetric(vertical: 4),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Expanded(
                child: Text(
                  'x${item['quantity']} ${item['item_name']}',
                  style: const TextStyle(fontSize: 14),
                ),
              ),
              Text(
                AppHelpers.formatCurrency(item['total_price']),
                style: const TextStyle(fontWeight: FontWeight.w500),
              ),
            ],
          ),
        )).toList(),
      ],
    );
  }

  Widget _buildPriceCard() {
    return _InfoSection(
      title: '💰 Thanh toán',
      children: [
        _PriceRow(label: 'Tổng đơn hàng', value: _order!.subtotal),
        _PriceRow(
          label: 'Phí giao hàng (của bạn)',
          value: _order!.deliveryFee,
          isHighlight: true,
        ),
        const Divider(),
        _PriceRow(
          label: 'Khách thanh toán',
          value: _order!.totalAmount,
          isBold: true,
        ),
      ],
    );
  }

  Widget _buildHistoryCard() {
    if (_history.isEmpty) return const SizedBox.shrink();

    return _InfoSection(
      title: '📋 Lịch sử trạng thái',
      children: _history.map<Widget>((h) => _TimelineItem(
        status: h['status'] ?? '',
        note: h['note'] ?? '',
        time: h['created_at']?.toString() ?? '',
      )).toList(),
    );
  }

  Widget _buildBottomActions() {
    final status = _order!.status;

    return Container(
      padding: const EdgeInsets.all(16),
      decoration: const BoxDecoration(
        color: Colors.white,
        boxShadow: [BoxShadow(color: Colors.black12, blurRadius: 10)],
      ),
      child: Row(
        children: [
          if (status == OrderStatus.accepted) ...[
            Expanded(
              child: PrimaryButton(
                text: 'Đã lấy hàng',
                icon: Icons.shopping_bag_rounded,
                onPressed: () => _updateStatus('picked_up', 'Đã lấy hàng'),
              ),
            ),
          ] else if (status == OrderStatus.pickedUp) ...[
            Expanded(
              child: PrimaryButton(
                text: 'Bắt đầu giao',
                icon: Icons.delivery_dining_rounded,
                onPressed: () => _updateStatus('delivering', 'Bắt đầu giao hàng'),
              ),
            ),
          ] else if (status == OrderStatus.delivering) ...[
            Expanded(
              child: PrimaryButton(
                text: 'Xác nhận giao hàng',
                icon: Icons.check_circle_rounded,
                onPressed: () {
                  Navigator.push(
                    context,
                    MaterialPageRoute(
                      builder: (_) => DeliveryConfirmScreen(order: _order!),
                    ),
                  ).then((_) => _loadOrderDetail());
                },
              ),
            ),
          ] else if (status == OrderStatus.pending) ...[
            const Expanded(
              child: Center(
                child: Text(
                  'Đơn đang chờ tài xế nhận',
                  style: TextStyle(color: Colors.grey),
                ),
              ),
            ),
          ] else ...[
            Expanded(
              child: Center(
                child: Text(
                  OrderStatus.toVietnamese(status),
                  style: TextStyle(
                    color: AppHelpers.getStatusColor(status),
                    fontWeight: FontWeight.bold,
                  ),
                ),
              ),
            ),
          ],
        ],
      ),
    );
  }
}

class _InfoSection extends StatelessWidget {
  final String title;
  final List<Widget> children;

  const _InfoSection({required this.title, required this.children});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(AppConstants.radiusMedium),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withOpacity(0.06),
            blurRadius: 10,
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(title,
              style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 15)),
          const SizedBox(height: 10),
          const Divider(height: 1),
          const SizedBox(height: 10),
          ...children,
        ],
      ),
    );
  }
}

class _InfoRow extends StatelessWidget {
  final String label;
  final String value;
  final Widget? trailing;

  const _InfoRow({required this.label, required this.value, this.trailing});

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 4),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          SizedBox(
            width: 80,
            child: Text(label, style: const TextStyle(color: Colors.grey, fontSize: 13)),
          ),
          Expanded(
            child: Text(value, style: const TextStyle(fontWeight: FontWeight.w500)),
          ),
          if (trailing != null) trailing!,
        ],
      ),
    );
  }
}

class _PriceRow extends StatelessWidget {
  final String label;
  final double value;
  final bool isHighlight;
  final bool isBold;

  const _PriceRow({
    required this.label,
    required this.value,
    this.isHighlight = false,
    this.isBold = false,
  });

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 4),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(label, style: TextStyle(color: isBold ? Colors.black : Colors.grey)),
          Text(
            AppHelpers.formatCurrency(value),
            style: TextStyle(
              color: isHighlight ? const Color(AppConstants.primaryColor) : Colors.black87,
              fontWeight: (isHighlight || isBold) ? FontWeight.bold : FontWeight.normal,
              fontSize: isHighlight || isBold ? 15 : 14,
            ),
          ),
        ],
      ),
    );
  }
}

class _TimelineItem extends StatelessWidget {
  final String status;
  final String note;
  final String time;

  const _TimelineItem({
    required this.status,
    required this.note,
    required this.time,
  });

  @override
  Widget build(BuildContext context) {
    final color = AppHelpers.getStatusColor(status);
    final icon = AppHelpers.getStatusIcon(status);

    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 6),
      child: Row(
        children: [
          Container(
            padding: const EdgeInsets.all(6),
            decoration: BoxDecoration(
              color: color.withOpacity(0.1),
              shape: BoxShape.circle,
            ),
            child: Icon(icon, size: 16, color: color),
          ),
          const SizedBox(width: 10),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(note, style: const TextStyle(fontSize: 13, fontWeight: FontWeight.w500)),
                Text(
                  AppHelpers.formatDateTime(time),
                  style: const TextStyle(fontSize: 11, color: Colors.grey),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
