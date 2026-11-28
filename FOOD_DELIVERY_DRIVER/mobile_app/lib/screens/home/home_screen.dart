// ============================================================
// lib/screens/home/home_screen.dart - Trang chủ tài xế
// ============================================================
import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../../providers/auth_provider.dart';
import '../../providers/order_provider.dart';
import '../../utils/constants.dart';
import '../../utils/helpers.dart';
import '../../widgets/common_widgets.dart';
import '../orders/order_detail_screen.dart';
import '../notifications/notifications_screen.dart';

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  Map<String, dynamic>? _dashboardData;
  bool _isLoading = true;

  @override
  void initState() {
    super.initState();
    _loadDashboard();
  }

  Future<void> _loadDashboard() async {
    setState(() => _isLoading = true);
    try {
      final response = await ApiService.getDashboard();
      setState(() {
        _dashboardData = response['data'];
        _isLoading = false;
      });
    } catch (e) {
      setState(() => _isLoading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final driver = context.watch<AuthProvider>().driver;

    return Scaffold(
      backgroundColor: const Color(AppConstants.backgroundColor),
      body: RefreshIndicator(
        onRefresh: _loadDashboard,
        color: const Color(AppConstants.primaryColor),
        child: CustomScrollView(
          slivers: [
            // AppBar với gradient
            SliverAppBar(
              expandedHeight: 180,
              floating: false,
              pinned: true,
              backgroundColor: const Color(AppConstants.primaryColor),
              actions: [
                IconButton(
                  icon: Stack(
                    children: [
                      const Icon(Icons.notifications_rounded, color: Colors.white),
                      if ((_dashboardData?['stats']?['unread_notifications'] ?? 0) > 0)
                        Positioned(
                          right: 0,
                          top: 0,
                          child: Container(
                            width: 10,
                            height: 10,
                            decoration: const BoxDecoration(
                              color: Colors.red,
                              shape: BoxShape.circle,
                            ),
                          ),
                        ),
                    ],
                  ),
                  onPressed: () {
                    Navigator.push(
                      context,
                      MaterialPageRoute(
                          builder: (_) => const NotificationsScreen()),
                    );
                  },
                ),
              ],
              flexibleSpace: FlexibleSpaceBar(
                background: Container(
                  decoration: const BoxDecoration(
                    gradient: LinearGradient(
                      begin: Alignment.topLeft,
                      end: Alignment.bottomRight,
                      colors: [
                        Color(AppConstants.primaryColor),
                        Color(0xFFFF8C61),
                      ],
                    ),
                  ),
                  child: Padding(
                    padding:
                        const EdgeInsets.fromLTRB(20, 60, 20, 16),
                    child: Row(
                      children: [
                        // Avatar
                        CircleAvatar(
                          radius: 36,
                          backgroundColor: Colors.white,
                          backgroundImage: (driver?.avatarUrl != null &&
                                  driver!.avatarUrl!.isNotEmpty)
                              ? NetworkImage(
                                  '${AppConstants.baseUrl.replaceAll('/api', '')}${driver.avatarUrl}')
                              : null,
                          child: (driver?.avatarUrl == null)
                              ? const Icon(
                                  Icons.person_rounded,
                                  size: 40,
                                  color: Color(AppConstants.primaryColor),
                                )
                              : null,
                        ),
                        const SizedBox(width: 16),
                        Expanded(
                          child: Column(
                            mainAxisAlignment: MainAxisAlignment.center,
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                'Xin chào, ${driver?.fullName ?? "Tài Xế"}! 👋',
                                style: const TextStyle(
                                  color: Colors.white,
                                  fontSize: 16,
                                  fontWeight: FontWeight.bold,
                                ),
                              ),
                              const SizedBox(height: 4),
                              Row(
                                children: [
                                  Icon(
                                    Icons.star_rounded,
                                    color: Colors.amber,
                                    size: 16,
                                  ),
                                  const SizedBox(width: 4),
                                  Text(
                                    '${driver?.rating.toStringAsFixed(1) ?? "5.0"} • ${driver?.totalDeliveries ?? 0} đơn',
                                    style: const TextStyle(
                                      color: Colors.white70,
                                      fontSize: 12,
                                    ),
                                  ),
                                ],
                              ),
                            ],
                          ),
                        ),
                        // Toggle trạng thái
                        Consumer<AuthProvider>(
                          builder: (ctx, auth, _) => GestureDetector(
                            onTap: () async {
                              await auth.toggleOnlineStatus();
                              _loadDashboard();
                            },
                            child: Container(
                              padding: const EdgeInsets.symmetric(
                                horizontal: 12,
                                vertical: 6,
                              ),
                              decoration: BoxDecoration(
                                color: auth.driver?.isOnline == true
                                    ? Colors.green
                                    : Colors.grey.shade600,
                                borderRadius: BorderRadius.circular(20),
                              ),
                              child: Row(
                                mainAxisSize: MainAxisSize.min,
                                children: [
                                  Container(
                                    width: 8,
                                    height: 8,
                                    decoration: const BoxDecoration(
                                      color: Colors.white,
                                      shape: BoxShape.circle,
                                    ),
                                  ),
                                  const SizedBox(width: 6),
                                  Text(
                                    auth.driver?.isOnline == true
                                        ? 'Online'
                                        : 'Offline',
                                    style: const TextStyle(
                                      color: Colors.white,
                                      fontSize: 12,
                                      fontWeight: FontWeight.bold,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                          ),
                        ),
                      ],
                    ),
                  ),
                ),
              ),
            ),

            // Nội dung chính
            SliverPadding(
              padding: const EdgeInsets.all(AppConstants.paddingMedium),
              sliver: SliverList(
                delegate: SliverChildListDelegate([
                  if (_isLoading)
                    const Center(
                      child: Padding(
                        padding: EdgeInsets.all(40),
                        child: CircularProgressIndicator(
                          color: Color(AppConstants.primaryColor),
                        ),
                      ),
                    )
                  else ...[
                    // Thống kê hôm nay
                    _buildTodayStats(),
                    const SizedBox(height: 20),

                    // Đơn hàng đang giao
                    _buildActiveOrders(),
                    const SizedBox(height: 20),

                    // Đơn hàng mới
                    _buildAvailableOrdersPreview(),
                  ],
                ]),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildTodayStats() {
    final stats = _dashboardData?['stats'];
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const Text(
          '📊 Thống kê hôm nay',
          style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold),
        ),
        const SizedBox(height: 12),
        Row(
          children: [
            Expanded(
              child: InfoCard(
                icon: Icons.assignment_turned_in_rounded,
                title: 'Đơn hoàn thành',
                value: '${stats?['total_orders_today'] ?? 0}',
                color: const Color(AppConstants.successColor),
              ),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: InfoCard(
                icon: Icons.payments_rounded,
                title: 'Thu nhập',
                value: AppHelpers.formatCurrency(stats?['total_earnings_today'] ?? 0),
                color: const Color(AppConstants.primaryColor),
              ),
            ),
          ],
        ),
        const SizedBox(height: 12),
        Row(
          children: [
            Expanded(
              child: InfoCard(
                icon: Icons.delivery_dining_rounded,
                title: 'Đang giao',
                value: '${stats?['active_orders_count'] ?? 0}',
                color: Colors.blue,
              ),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: InfoCard(
                icon: Icons.notifications_active_rounded,
                title: 'Thông báo mới',
                value: '${stats?['unread_notifications'] ?? 0}',
                color: Colors.orange,
              ),
            ),
          ],
        ),
      ],
    );
  }

  Widget _buildActiveOrders() {
    final activeOrders = _dashboardData?['active_orders'] as List? ?? [];
    if (activeOrders.isEmpty) return const SizedBox.shrink();

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            const Text(
              '🛵 Đang giao hàng',
              style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold),
            ),
            Chip(
              label: Text('${activeOrders.length}'),
              backgroundColor: const Color(AppConstants.accentColor),
              labelStyle: const TextStyle(
                color: Color(AppConstants.primaryColor),
                fontWeight: FontWeight.bold,
              ),
            ),
          ],
        ),
        const SizedBox(height: 8),
        ...activeOrders.map((order) => _buildActiveOrderCard(order)),
      ],
    );
  }

  Widget _buildActiveOrderCard(Map<String, dynamic> order) {
    return Card(
      margin: const EdgeInsets.only(bottom: 8),
      child: ListTile(
        leading: Container(
          padding: const EdgeInsets.all(8),
          decoration: BoxDecoration(
            color: const Color(AppConstants.primaryColor).withOpacity(0.1),
            borderRadius: BorderRadius.circular(8),
          ),
          child: const Icon(
            Icons.delivery_dining_rounded,
            color: Color(AppConstants.primaryColor),
          ),
        ),
        title: Text(
          order['restaurant_name'] ?? 'Nhà hàng',
          style: const TextStyle(fontWeight: FontWeight.bold),
        ),
        subtitle: Text(
          order['delivery_address'] ?? '',
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
          style: const TextStyle(fontSize: 12),
        ),
        trailing: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          crossAxisAlignment: CrossAxisAlignment.end,
          children: [
            Text(
              AppHelpers.formatCurrency(order['delivery_fee']),
              style: const TextStyle(
                color: Color(AppConstants.primaryColor),
                fontWeight: FontWeight.bold,
              ),
            ),
            OrderStatusChip(status: order['status'] ?? ''),
          ],
        ),
        onTap: () {
          Navigator.push(
            context,
            MaterialPageRoute(
              builder: (_) => OrderDetailScreen(orderId: order['id']),
            ),
          );
        },
      ),
    );
  }

  Widget _buildAvailableOrdersPreview() {
    return Consumer<OrderProvider>(
      builder: (ctx, orderProvider, _) {
        return Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                const Text(
                  '🔔 Đơn hàng mới',
                  style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold),
                ),
                TextButton(
                  onPressed: () {
                    // Chuyển sang tab Đơn hàng
                  },
                  child: const Text('Xem tất cả'),
                ),
              ],
            ),
            if (orderProvider.availableOrders.isEmpty)
              Container(
                padding: const EdgeInsets.all(24),
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(AppConstants.radiusMedium),
                ),
                child: const Center(
                  child: Column(
                    children: [
                      Icon(Icons.inbox_rounded, size: 40, color: Colors.grey),
                      SizedBox(height: 8),
                      Text(
                        'Chưa có đơn hàng mới',
                        style: TextStyle(color: Colors.grey),
                      ),
                    ],
                  ),
                ),
              ),
          ],
        );
      },
    );
  }
}
