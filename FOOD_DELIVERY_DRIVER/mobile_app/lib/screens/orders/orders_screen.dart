// ============================================================
// lib/screens/orders/orders_screen.dart - Màn hình đơn hàng
// ============================================================
import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../../providers/order_provider.dart';
import '../../models/order_model.dart';
import '../../utils/constants.dart';
import '../../utils/helpers.dart';
import '../../widgets/common_widgets.dart';
import 'order_detail_screen.dart';

class OrdersScreen extends StatefulWidget {
  const OrdersScreen({super.key});

  @override
  State<OrdersScreen> createState() => _OrdersScreenState();
}

class _OrdersScreenState extends State<OrdersScreen>
    with SingleTickerProviderStateMixin {
  late TabController _tabController;

  @override
  void initState() {
    super.initState();
    _tabController = TabController(length: 3, vsync: this);
    _loadOrders();
  }

  void _loadOrders() {
    final provider = context.read<OrderProvider>();
    provider.fetchAvailableOrders();
    provider.fetchActiveOrders();
    provider.fetchOrderHistory();
  }

  @override
  void dispose() {
    _tabController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Đơn Hàng'),
        actions: [
          IconButton(
            icon: const Icon(Icons.refresh_rounded),
            onPressed: _loadOrders,
          ),
        ],
        bottom: TabBar(
          controller: _tabController,
          labelColor: Colors.white,
          unselectedLabelColor: Colors.white70,
          indicatorColor: Colors.white,
          indicatorWeight: 3,
          tabs: [
            Consumer<OrderProvider>(
              builder: (ctx, p, _) => Tab(
                child: Row(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    const Text('Chờ nhận'),
                    if (p.availableOrders.isNotEmpty) ...[
                      const SizedBox(width: 6),
                      Container(
                        padding: const EdgeInsets.symmetric(
                            horizontal: 6, vertical: 2),
                        decoration: const BoxDecoration(
                          color: Colors.red,
                          shape: BoxShape.circle,
                        ),
                        child: Text(
                          '${p.availableOrders.length}',
                          style: const TextStyle(fontSize: 11, color: Colors.white),
                        ),
                      ),
                    ],
                  ],
                ),
              ),
            ),
            const Tab(text: 'Đang giao'),
            const Tab(text: 'Lịch sử'),
          ],
        ),
      ),
      body: TabBarView(
        controller: _tabController,
        children: [
          _PendingOrdersTab(onRefresh: _loadOrders),
          _ActiveOrdersTab(onRefresh: _loadOrders),
          _HistoryTab(onRefresh: _loadOrders),
        ],
      ),
    );
  }
}

// ===== Tab đơn chờ nhận =====
class _PendingOrdersTab extends StatelessWidget {
  final VoidCallback onRefresh;
  const _PendingOrdersTab({required this.onRefresh});

  @override
  Widget build(BuildContext context) {
    return Consumer<OrderProvider>(
      builder: (ctx, provider, _) {
        if (provider.isLoading) {
          return const Center(
            child: CircularProgressIndicator(
                color: Color(AppConstants.primaryColor)),
          );
        }

        if (provider.availableOrders.isEmpty) {
          return EmptyState(
            icon: Icons.inbox_rounded,
            title: 'Chưa có đơn hàng mới',
            subtitle: 'Kéo xuống để tải lại',
            buttonText: 'Làm mới',
            onButtonPressed: onRefresh,
          );
        }

        return RefreshIndicator(
          onRefresh: () async => onRefresh(),
          child: ListView.builder(
            padding: const EdgeInsets.all(AppConstants.paddingMedium),
            itemCount: provider.availableOrders.length,
            itemBuilder: (ctx, i) => _OrderCard(
              order: provider.availableOrders[i],
              showActions: true,
            ),
          ),
        );
      },
    );
  }
}

// ===== Tab đang giao =====
class _ActiveOrdersTab extends StatelessWidget {
  final VoidCallback onRefresh;
  const _ActiveOrdersTab({required this.onRefresh});

  @override
  Widget build(BuildContext context) {
    return Consumer<OrderProvider>(
      builder: (ctx, provider, _) {
        if (provider.activeOrders.isEmpty) {
          return const EmptyState(
            icon: Icons.delivery_dining_rounded,
            title: 'Không có đơn đang giao',
            subtitle: 'Nhận đơn hàng mới để bắt đầu',
          );
        }

        return RefreshIndicator(
          onRefresh: () async => onRefresh(),
          child: ListView.builder(
            padding: const EdgeInsets.all(AppConstants.paddingMedium),
            itemCount: provider.activeOrders.length,
            itemBuilder: (ctx, i) => _OrderCard(
              order: provider.activeOrders[i],
              showActions: false,
            ),
          ),
        );
      },
    );
  }
}

// ===== Tab lịch sử =====
class _HistoryTab extends StatelessWidget {
  final VoidCallback onRefresh;
  const _HistoryTab({required this.onRefresh});

  @override
  Widget build(BuildContext context) {
    return Consumer<OrderProvider>(
      builder: (ctx, provider, _) {
        if (provider.isLoading) {
          return const Center(
              child: CircularProgressIndicator(
                  color: Color(AppConstants.primaryColor)));
        }

        if (provider.orderHistory.isEmpty) {
          return const EmptyState(
            icon: Icons.history_rounded,
            title: 'Chưa có lịch sử giao hàng',
            subtitle: 'Hoàn thành đơn đầu tiên của bạn!',
          );
        }

        return RefreshIndicator(
          onRefresh: () async => onRefresh(),
          child: ListView.builder(
            padding: const EdgeInsets.all(AppConstants.paddingMedium),
            itemCount: provider.orderHistory.length,
            itemBuilder: (ctx, i) => _OrderCard(
              order: provider.orderHistory[i],
              showActions: false,
            ),
          ),
        );
      },
    );
  }
}

// ===== Card đơn hàng =====
class _OrderCard extends StatelessWidget {
  final OrderModel order;
  final bool showActions;

  const _OrderCard({required this.order, required this.showActions});

  @override
  Widget build(BuildContext context) {
    return Card(
      margin: const EdgeInsets.only(bottom: 12),
      child: InkWell(
        borderRadius: BorderRadius.circular(AppConstants.radiusMedium),
        onTap: () {
          Navigator.push(
            context,
            MaterialPageRoute(
              builder: (_) => OrderDetailScreen(orderId: order.id),
            ),
          );
        },
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              // Header
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Text(
                    '#${order.orderCode}',
                    style: const TextStyle(
                      fontWeight: FontWeight.bold,
                      fontSize: 15,
                      color: Color(AppConstants.secondaryColor),
                    ),
                  ),
                  OrderStatusChip(status: order.status),
                ],
              ),
              const SizedBox(height: 10),
              const Divider(height: 1),
              const SizedBox(height: 10),

              // Nhà hàng
              Row(
                children: [
                  const Icon(Icons.storefront_rounded,
                      size: 16, color: Color(AppConstants.primaryColor)),
                  const SizedBox(width: 6),
                  Expanded(
                    child: Text(
                      order.restaurantName ?? 'Nhà hàng',
                      style: const TextStyle(fontWeight: FontWeight.w600),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 6),

              // Địa chỉ giao
              Row(
                children: [
                  const Icon(Icons.location_on_rounded,
                      size: 16, color: Colors.red),
                  const SizedBox(width: 6),
                  Expanded(
                    child: Text(
                      order.deliveryAddress,
                      style: const TextStyle(fontSize: 13, color: Colors.grey),
                      maxLines: 2,
                      overflow: TextOverflow.ellipsis,
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 6),

              // Khách hàng
              Row(
                children: [
                  const Icon(Icons.person_rounded,
                      size: 16, color: Colors.blue),
                  const SizedBox(width: 6),
                  Text(
                    '${order.customerName} • ${order.customerPhone}',
                    style: const TextStyle(fontSize: 13, color: Colors.grey),
                  ),
                ],
              ),
              const SizedBox(height: 10),
              const Divider(height: 1),
              const SizedBox(height: 10),

              // Giá và actions
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        'Phí giao: ${AppHelpers.formatCurrency(order.deliveryFee)}',
                        style: const TextStyle(
                          color: Color(AppConstants.primaryColor),
                          fontWeight: FontWeight.bold,
                          fontSize: 15,
                        ),
                      ),
                      Text(
                        'Tổng đơn: ${AppHelpers.formatCurrency(order.totalAmount)}',
                        style: const TextStyle(
                          color: Colors.grey,
                          fontSize: 12,
                        ),
                      ),
                    ],
                  ),
                  if (showActions)
                    _buildAcceptButton(context),
                ],
              ),

              // Ghi chú
              if (order.note != null && order.note!.isNotEmpty) ...[
                const SizedBox(height: 8),
                Container(
                  padding:
                      const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
                  decoration: BoxDecoration(
                    color: Colors.amber.shade50,
                    borderRadius: BorderRadius.circular(8),
                    border: Border.all(color: Colors.amber.shade200),
                  ),
                  child: Row(
                    children: [
                      const Icon(Icons.note_rounded,
                          size: 14, color: Colors.amber),
                      const SizedBox(width: 6),
                      Expanded(
                        child: Text(
                          order.note!,
                          style: const TextStyle(
                              fontSize: 12, color: Colors.black87),
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ],
          ),
        ),
      ),
    );
  }

  Widget _buildAcceptButton(BuildContext context) {
    return Consumer<OrderProvider>(
      builder: (ctx, provider, _) => Row(
        children: [
          OutlinedButton(
            onPressed: () async {
              final confirm = await AppHelpers.showConfirmDialog(
                context,
                title: 'Từ chối đơn',
                message: 'Bạn có chắc muốn từ chối đơn này?',
                confirmText: 'Từ chối',
                confirmColor: Colors.red,
              );
              if (confirm) {
                await ApiService.rejectOrder(order.id);
                provider.fetchAvailableOrders();
              }
            },
            style: OutlinedButton.styleFrom(
              side: const BorderSide(color: Colors.red),
              foregroundColor: Colors.red,
              padding:
                  const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
            ),
            child: const Text('Từ chối'),
          ),
          const SizedBox(width: 8),
          ElevatedButton(
            onPressed: () async {
              final success = await provider.acceptOrder(order.id);
              if (success && ctx.mounted) {
                AppHelpers.showSuccess(ctx, 'Đã nhận đơn hàng!');
              } else if (!success && ctx.mounted) {
                AppHelpers.showError(
                    ctx, provider.errorMessage ?? 'Lỗi nhận đơn');
              }
            },
            style: ElevatedButton.styleFrom(
              padding:
                  const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
            ),
            child: const Text('Nhận đơn'),
          ),
        ],
      ),
    );
  }
}
