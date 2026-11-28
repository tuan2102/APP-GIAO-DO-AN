// ============================================================
// lib/screens/orders/delivery_confirm_screen.dart
// ============================================================
import 'dart:io';
import 'package:flutter/material.dart';
import 'package:image_picker/image_picker.dart';
import 'package:http/http.dart' as http;
import 'package:http_parser/http_parser.dart';
import '../../models/order_model.dart';
import '../../services/api_service.dart';
import '../../utils/constants.dart';
import '../../utils/helpers.dart';
import '../../widgets/common_widgets.dart';

class DeliveryConfirmScreen extends StatefulWidget {
  final OrderModel order;
  const DeliveryConfirmScreen({super.key, required this.order});

  @override
  State<DeliveryConfirmScreen> createState() => _DeliveryConfirmScreenState();
}

class _DeliveryConfirmScreenState extends State<DeliveryConfirmScreen> {
  File? _photo;
  final _noteController = TextEditingController();
  final _otpController = TextEditingController();
  bool _isSubmitting = false;
  final _picker = ImagePicker();

  Future<void> _pickImage(ImageSource source) async {
    try {
      final pickedFile = await _picker.pickImage(
        source: source,
        imageQuality: 80,
        maxWidth: 1024,
      );
      if (pickedFile != null) {
        setState(() => _photo = File(pickedFile.path));
      }
    } catch (e) {
      if (mounted) {
        AppHelpers.showError(context, 'Không thể chọn ảnh. Kiểm tra quyền camera.');
      }
    }
  }

  Future<void> _confirmDelivery() async {
    setState(() => _isSubmitting = true);

    try {
      final token = await ApiService.getToken();
      final uri = Uri.parse(
        '${AppConstants.baseUrl}/delivery/${widget.order.id}/confirm',
      );

      final request = http.MultipartRequest('POST', uri)
        ..headers['Authorization'] = 'Bearer $token';

      if (_noteController.text.isNotEmpty) {
        request.fields['note'] = _noteController.text;
      }

      if (_otpController.text.isNotEmpty) {
        request.fields['otp_code'] = _otpController.text;
      }

      if (_photo != null) {
        request.files.add(await http.MultipartFile.fromPath(
          'photo',
          _photo!.path,
          contentType: MediaType('image', 'jpeg'),
        ));
      }

      final streamedResponse = await request.send();
      final response = await http.Response.fromStream(streamedResponse);

      if (response.statusCode == 200) {
        if (mounted) {
          AppHelpers.showSuccess(context, 'Xác nhận giao hàng thành công! 🎉');
          Navigator.pop(context, true);
        }
      } else {
        throw ApiException(message: 'Xác nhận thất bại', statusCode: response.statusCode);
      }
    } on ApiException catch (e) {
      if (mounted) AppHelpers.showError(context, e.message);
    } catch (e) {
      if (mounted) AppHelpers.showError(context, 'Lỗi kết nối. Thử lại sau.');
    } finally {
      if (mounted) setState(() => _isSubmitting = false);
    }
  }

  @override
  void dispose() {
    _noteController.dispose();
    _otpController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Xác Nhận Giao Hàng'),
      ),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(AppConstants.paddingMedium),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            // Thông tin đơn
            Container(
              padding: const EdgeInsets.all(16),
              decoration: BoxDecoration(
                gradient: const LinearGradient(
                  colors: [
                    Color(AppConstants.primaryColor),
                    Color(0xFFFF8C61),
                  ],
                ),
                borderRadius: BorderRadius.circular(AppConstants.radiusMedium),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text(
                    '📦 Thông tin giao hàng',
                    style: TextStyle(
                        color: Colors.white,
                        fontWeight: FontWeight.bold,
                        fontSize: 16),
                  ),
                  const SizedBox(height: 10),
                  Text(
                    '📍 ${widget.order.deliveryAddress}',
                    style: const TextStyle(color: Colors.white, fontSize: 14),
                  ),
                  const SizedBox(height: 4),
                  Text(
                    '👤 ${widget.order.customerName} • ${widget.order.customerPhone}',
                    style: const TextStyle(color: Colors.white70, fontSize: 13),
                  ),
                  const SizedBox(height: 4),
                  Text(
                    '💰 Phí giao: ${AppHelpers.formatCurrency(widget.order.deliveryFee)}',
                    style: const TextStyle(
                        color: Colors.white,
                        fontWeight: FontWeight.bold,
                        fontSize: 15),
                  ),
                ],
              ),
            ),

            const SizedBox(height: 20),

            // Chụp ảnh xác nhận
            const Text(
              '📷 Ảnh xác nhận (tùy chọn)',
              style: TextStyle(fontWeight: FontWeight.bold, fontSize: 15),
            ),
            const SizedBox(height: 8),
            GestureDetector(
              onTap: () => _showPhotoOptions(),
              child: Container(
                height: 180,
                width: double.infinity,
                decoration: BoxDecoration(
                  color: Colors.grey.shade100,
                  borderRadius: BorderRadius.circular(AppConstants.radiusMedium),
                  border: Border.all(
                    color: Colors.grey.shade300,
                    width: 2,
                    style: BorderStyle.solid,
                  ),
                ),
                child: _photo != null
                    ? ClipRRect(
                        borderRadius:
                            BorderRadius.circular(AppConstants.radiusMedium),
                        child: Image.file(_photo!, fit: BoxFit.cover),
                      )
                    : Column(
                        mainAxisAlignment: MainAxisAlignment.center,
                        children: [
                          Icon(Icons.camera_alt_rounded,
                              size: 48, color: Colors.grey.shade400),
                          const SizedBox(height: 8),
                          Text(
                            'Nhấn để chụp ảnh xác nhận',
                            style: TextStyle(color: Colors.grey.shade500),
                          ),
                        ],
                      ),
              ),
            ),

            const SizedBox(height: 20),

            // Mã OTP
            const Text(
              '🔑 Mã xác nhận (OTP)',
              style: TextStyle(fontWeight: FontWeight.bold, fontSize: 15),
            ),
            const SizedBox(height: 8),
            TextFormField(
              controller: _otpController,
              keyboardType: TextInputType.number,
              maxLength: 6,
              decoration: const InputDecoration(
                hintText: 'Nhập mã OTP từ khách hàng (nếu có)',
                prefixIcon: Icon(Icons.key_rounded,
                    color: Color(AppConstants.primaryColor)),
                counterText: '',
              ),
            ),

            const SizedBox(height: 16),

            // Ghi chú
            const Text(
              '📝 Ghi chú',
              style: TextStyle(fontWeight: FontWeight.bold, fontSize: 15),
            ),
            const SizedBox(height: 8),
            TextFormField(
              controller: _noteController,
              maxLines: 3,
              decoration: const InputDecoration(
                hintText: 'Ghi chú về quá trình giao hàng (tùy chọn)',
                alignLabelWithHint: true,
              ),
            ),

            const SizedBox(height: 32),

            // Nút xác nhận
            PrimaryButton(
              text: 'XÁC NHẬN GIAO HÀNG THÀNH CÔNG ✅',
              isLoading: _isSubmitting,
              onPressed: () async {
                final confirm = await AppHelpers.showConfirmDialog(
                  context,
                  title: 'Xác nhận hoàn thành',
                  message:
                      'Bạn đã giao hàng thành công cho ${widget.order.customerName}?',
                  confirmText: 'Xác nhận',
                );
                if (confirm) _confirmDelivery();
              },
            ),
          ],
        ),
      ),
    );
  }

  void _showPhotoOptions() {
    showModalBottomSheet(
      context: context,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
      ),
      builder: (_) => Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const Text(
              'Chọn ảnh',
              style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold),
            ),
            const SizedBox(height: 16),
            ListTile(
              leading: const Icon(Icons.camera_alt_rounded,
                  color: Color(AppConstants.primaryColor)),
              title: const Text('Chụp ảnh'),
              onTap: () {
                Navigator.pop(context);
                _pickImage(ImageSource.camera);
              },
            ),
            ListTile(
              leading: const Icon(Icons.photo_library_rounded,
                  color: Color(AppConstants.primaryColor)),
              title: const Text('Chọn từ thư viện'),
              onTap: () {
                Navigator.pop(context);
                _pickImage(ImageSource.gallery);
              },
            ),
          ],
        ),
      ),
    );
  }
}
