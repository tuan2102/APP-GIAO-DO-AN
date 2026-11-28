// ============================================================
// lib/screens/profile/profile_screen.dart - Hồ sơ cá nhân
// ============================================================
import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../../providers/auth_provider.dart';
import '../../utils/constants.dart';
import '../../utils/helpers.dart';
import '../../widgets/common_widgets.dart';
import '../auth/login_screen.dart';

class ProfileScreen extends StatelessWidget {
  const ProfileScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(AppConstants.backgroundColor),
      appBar: AppBar(
        title: const Text('Hồ Sơ Cá Nhân'),
        actions: [
          IconButton(
            icon: const Icon(Icons.edit_rounded),
            onPressed: () {
              Navigator.push(
                context,
                MaterialPageRoute(builder: (_) => const EditProfileScreen()),
              );
            },
          ),
        ],
      ),
      body: Consumer<AuthProvider>(
        builder: (ctx, auth, _) {
          final driver = auth.driver;
          if (driver == null) return const SizedBox.shrink();

          return SingleChildScrollView(
            padding: const EdgeInsets.all(AppConstants.paddingMedium),
            child: Column(
              children: [
                // Avatar và tên
                Container(
                  width: double.infinity,
                  padding: const EdgeInsets.all(24),
                  decoration: BoxDecoration(
                    gradient: const LinearGradient(
                      colors: [
                        Color(AppConstants.primaryColor),
                        Color(0xFFFF8C61)
                      ],
                    ),
                    borderRadius:
                        BorderRadius.circular(AppConstants.radiusMedium),
                  ),
                  child: Column(
                    children: [
                      Stack(
                        children: [
                          CircleAvatar(
                            radius: 50,
                            backgroundColor: Colors.white,
                            backgroundImage: driver.avatarUrl != null
                                ? NetworkImage(
                                    '${AppConstants.baseUrl.replaceAll('/api', '')}${driver.avatarUrl}')
                                : null,
                            child: driver.avatarUrl == null
                                ? const Icon(Icons.person_rounded,
                                    size: 55,
                                    color: Color(AppConstants.primaryColor))
                                : null,
                          ),
                          Positioned(
                            bottom: 0,
                            right: 0,
                            child: Container(
                              padding: const EdgeInsets.all(4),
                              decoration: const BoxDecoration(
                                color: Colors.white,
                                shape: BoxShape.circle,
                              ),
                              child: Icon(
                                driver.isOnline
                                    ? Icons.circle
                                    : Icons.circle_outlined,
                                color: driver.isOnline
                                    ? Colors.green
                                    : Colors.grey,
                                size: 16,
                              ),
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 12),
                      Text(
                        driver.fullName,
                        style: const TextStyle(
                          color: Colors.white,
                          fontSize: 22,
                          fontWeight: FontWeight.bold,
                        ),
                      ),
                      const SizedBox(height: 4),
                      Text(
                        driver.phone,
                        style: const TextStyle(color: Colors.white70),
                      ),
                      const SizedBox(height: 12),
                      Row(
                        mainAxisAlignment: MainAxisAlignment.center,
                        children: [
                          _StatChip(
                              icon: Icons.star_rounded,
                              value:
                                  driver.rating.toStringAsFixed(1),
                              label: 'Điểm',
                              color: Colors.amber),
                          const SizedBox(width: 16),
                          _StatChip(
                              icon: Icons.delivery_dining_rounded,
                              value: '${driver.totalDeliveries}',
                              label: 'Đơn',
                              color: Colors.white),
                        ],
                      ),
                    ],
                  ),
                ),

                const SizedBox(height: 20),

                // Thông tin chi tiết
                _buildInfoSection('📋 Thông tin tài khoản', [
                  _buildInfoTile(
                    icon: Icons.person_rounded,
                    label: 'Họ và tên',
                    value: driver.fullName,
                  ),
                  _buildInfoTile(
                    icon: Icons.phone_rounded,
                    label: 'Số điện thoại',
                    value: driver.phone,
                  ),
                  _buildInfoTile(
                    icon: Icons.email_rounded,
                    label: 'Email',
                    value: driver.email ?? 'Chưa cập nhật',
                  ),
                ]),

                const SizedBox(height: 12),

                _buildInfoSection('🛵 Thông tin phương tiện', [
                  _buildInfoTile(
                    icon: Icons.two_wheeler_rounded,
                    label: 'Loại xe',
                    value: _getVehicleLabel(driver.vehicleType),
                  ),
                  _buildInfoTile(
                    icon: Icons.confirmation_number_rounded,
                    label: 'Biển số',
                    value: driver.licensePlate ?? 'Chưa cập nhật',
                  ),
                  _buildInfoTile(
                    icon: Icons.verified_rounded,
                    label: 'Trạng thái',
                    value: driver.status == 'active' ? 'Đang hoạt động' : 'Tạm khóa',
                  ),
                ]),

                const SizedBox(height: 12),

                // Menu tùy chọn
                _buildInfoSection('⚙️ Cài đặt', [
                  _buildMenuTile(
                    icon: Icons.lock_rounded,
                    label: 'Đổi mật khẩu',
                    onTap: () {},
                  ),
                  _buildMenuTile(
                    icon: Icons.help_outline_rounded,
                    label: 'Hỗ trợ',
                    onTap: () {},
                  ),
                  _buildMenuTile(
                    icon: Icons.info_outline_rounded,
                    label: 'Về ứng dụng',
                    onTap: () {},
                  ),
                ]),

                const SizedBox(height: 20),

                // Nút đăng xuất
                SizedBox(
                  width: double.infinity,
                  child: OutlinedButton.icon(
                    onPressed: () async {
                      final confirm = await AppHelpers.showConfirmDialog(
                        context,
                        title: 'Đăng xuất',
                        message: 'Bạn có chắc muốn đăng xuất?',
                        confirmText: 'Đăng xuất',
                        confirmColor: Colors.red,
                      );
                      if (confirm && context.mounted) {
                        await auth.logout();
                        Navigator.of(context).pushAndRemoveUntil(
                          MaterialPageRoute(builder: (_) => const LoginScreen()),
                          (route) => false,
                        );
                      }
                    },
                    icon: const Icon(Icons.logout_rounded, color: Colors.red),
                    label: const Text(
                      'Đăng Xuất',
                      style: TextStyle(color: Colors.red, fontSize: 16),
                    ),
                    style: OutlinedButton.styleFrom(
                      side: const BorderSide(color: Colors.red),
                      padding: const EdgeInsets.symmetric(vertical: 14),
                    ),
                  ),
                ),
                const SizedBox(height: 20),
              ],
            ),
          );
        },
      ),
    );
  }

  Widget _buildInfoSection(String title, List<Widget> children) {
    return Container(
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(AppConstants.radiusMedium),
        boxShadow: [
          BoxShadow(
              color: Colors.black.withOpacity(0.06), blurRadius: 10),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 14, 16, 8),
            child: Text(title,
                style: const TextStyle(
                    fontWeight: FontWeight.bold, fontSize: 14,
                    color: Color(AppConstants.secondaryColor))),
          ),
          ...children,
        ],
      ),
    );
  }

  Widget _buildInfoTile({
    required IconData icon,
    required String label,
    required String value,
  }) {
    return ListTile(
      dense: true,
      leading: Icon(icon, color: const Color(AppConstants.primaryColor), size: 20),
      title: Text(label, style: const TextStyle(color: Colors.grey, fontSize: 12)),
      subtitle: Text(value,
          style: const TextStyle(
              fontWeight: FontWeight.w500,
              fontSize: 14,
              color: Colors.black87)),
    );
  }

  Widget _buildMenuTile({
    required IconData icon,
    required String label,
    required VoidCallback onTap,
  }) {
    return ListTile(
      dense: true,
      leading: Icon(icon, color: const Color(AppConstants.primaryColor), size: 20),
      title: Text(label),
      trailing: const Icon(Icons.chevron_right_rounded, color: Colors.grey),
      onTap: onTap,
    );
  }

  String _getVehicleLabel(String type) {
    switch (type) {
      case 'motorbike': return '🛵 Xe máy';
      case 'bicycle': return '🚲 Xe đạp';
      case 'car': return '🚗 Ô tô';
      default: return type;
    }
  }
}

class _StatChip extends StatelessWidget {
  final IconData icon;
  final String value;
  final String label;
  final Color color;

  const _StatChip({
    required this.icon,
    required this.value,
    required this.label,
    required this.color,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
      decoration: BoxDecoration(
        color: Colors.white.withOpacity(0.2),
        borderRadius: BorderRadius.circular(20),
      ),
      child: Row(
        children: [
          Icon(icon, color: color, size: 18),
          const SizedBox(width: 6),
          Column(
            children: [
              Text(value,
                  style: TextStyle(
                      color: color,
                      fontWeight: FontWeight.bold)),
              Text(label,
                  style: const TextStyle(color: Colors.white70, fontSize: 10)),
            ],
          ),
        ],
      ),
    );
  }
}

// ===== Màn hình chỉnh sửa hồ sơ =====
class EditProfileScreen extends StatefulWidget {
  const EditProfileScreen({super.key});

  @override
  State<EditProfileScreen> createState() => _EditProfileScreenState();
}

class _EditProfileScreenState extends State<EditProfileScreen> {
  final _formKey = GlobalKey<FormState>();
  final _nameController = TextEditingController();
  final _emailController = TextEditingController();
  bool _isLoading = false;

  @override
  void initState() {
    super.initState();
    final driver = context.read<AuthProvider>().driver;
    if (driver != null) {
      _nameController.text = driver.fullName;
      _emailController.text = driver.email ?? '';
    }
  }

  @override
  void dispose() {
    _nameController.dispose();
    _emailController.dispose();
    super.dispose();
  }

  Future<void> _save() async {
    if (!_formKey.currentState!.validate()) return;

    setState(() => _isLoading = true);
    try {
      await ApiService.updateProfile({
        'full_name': _nameController.text.trim(),
        'email': _emailController.text.trim().isEmpty
            ? null
            : _emailController.text.trim(),
      });

      if (mounted) {
        AppHelpers.showSuccess(context, 'Cập nhật thành công!');
        Navigator.pop(context);
      }
    } on ApiException catch (e) {
      if (mounted) AppHelpers.showError(context, e.message);
    } finally {
      if (mounted) setState(() => _isLoading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Chỉnh Sửa Hồ Sơ')),
      body: Padding(
        padding: const EdgeInsets.all(AppConstants.paddingMedium),
        child: Form(
          key: _formKey,
          child: Column(
            children: [
              TextFormField(
                controller: _nameController,
                decoration: const InputDecoration(
                  labelText: 'Họ và tên',
                  prefixIcon: Icon(Icons.person_rounded,
                      color: Color(AppConstants.primaryColor)),
                ),
                validator: (v) =>
                    v == null || v.trim().isEmpty ? 'Vui lòng nhập họ tên' : null,
              ),
              const SizedBox(height: 16),
              TextFormField(
                controller: _emailController,
                keyboardType: TextInputType.emailAddress,
                decoration: const InputDecoration(
                  labelText: 'Email',
                  prefixIcon: Icon(Icons.email_rounded,
                      color: Color(AppConstants.primaryColor)),
                ),
              ),
              const SizedBox(height: 24),
              PrimaryButton(
                text: 'Lưu thay đổi',
                isLoading: _isLoading,
                onPressed: _save,
              ),
            ],
          ),
        ),
      ),
    );
  }
}
