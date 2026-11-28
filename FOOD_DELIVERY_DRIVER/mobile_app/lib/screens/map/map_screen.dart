// ============================================================
// lib/screens/map/map_screen.dart - Bản đồ và dẫn đường
// ============================================================
import 'package:flutter/material.dart';
import 'package:google_maps_flutter/google_maps_flutter.dart';
import 'package:geolocator/geolocator.dart';
import 'package:url_launcher/url_launcher.dart';
import '../../models/order_model.dart';
import '../../utils/constants.dart';
import '../../utils/helpers.dart';

class MapScreen extends StatefulWidget {
  final OrderModel? order;
  const MapScreen({super.key, this.order});

  @override
  State<MapScreen> createState() => _MapScreenState();
}

class _MapScreenState extends State<MapScreen> {
  GoogleMapController? _mapController;
  Position? _currentPosition;
  Set<Marker> _markers = {};
  Set<Polyline> _polylines = {};
  bool _isLoading = true;
  bool _isHeadingToRestaurant = true;

  @override
  void initState() {
    super.initState();
    _initMap();
  }

  Future<void> _initMap() async {
    await _getCurrentLocation();
    _setupMarkers();
    setState(() => _isLoading = false);
  }

  Future<void> _getCurrentLocation() async {
    try {
      bool serviceEnabled = await Geolocator.isLocationServiceEnabled();
      if (!serviceEnabled) {
        if (mounted) {
          AppHelpers.showError(context, 'Vui lòng bật GPS');
        }
        return;
      }

      LocationPermission permission = await Geolocator.checkPermission();
      if (permission == LocationPermission.denied) {
        permission = await Geolocator.requestPermission();
        if (permission == LocationPermission.denied) {
          if (mounted) {
            AppHelpers.showError(context, 'Cần quyền truy cập vị trí');
          }
          return;
        }
      }

      _currentPosition = await Geolocator.getCurrentPosition(
        desiredAccuracy: LocationAccuracy.high,
      );
    } catch (e) {
      // Dùng vị trí mặc định TP.HCM nếu lỗi
      debugPrint('Lỗi lấy vị trí: $e');
    }
  }

  void _setupMarkers() {
    final markers = <Marker>{};

    // Vị trí tài xế
    if (_currentPosition != null) {
      markers.add(Marker(
        markerId: const MarkerId('driver'),
        position:
            LatLng(_currentPosition!.latitude, _currentPosition!.longitude),
        infoWindow: const InfoWindow(title: '🛵 Vị trí của bạn'),
        icon: BitmapDescriptor.defaultMarkerWithHue(BitmapDescriptor.hueBlue),
      ));
    }

    if (widget.order != null) {
      final order = widget.order!;

      // Vị trí nhà hàng
      if (order.restaurantLat != null && order.restaurantLng != null) {
        markers.add(Marker(
          markerId: const MarkerId('restaurant'),
          position: LatLng(order.restaurantLat!, order.restaurantLng!),
          infoWindow: InfoWindow(
            title: '🏪 ${order.restaurantName ?? "Nhà hàng"}',
            snippet: order.pickupAddress,
          ),
          icon:
              BitmapDescriptor.defaultMarkerWithHue(BitmapDescriptor.hueOrange),
        ));
      }

      // Vị trí khách hàng
      if (order.deliveryLat != null && order.deliveryLng != null) {
        markers.add(Marker(
          markerId: const MarkerId('customer'),
          position: LatLng(order.deliveryLat!, order.deliveryLng!),
          infoWindow: InfoWindow(
            title: '👤 ${order.customerName}',
            snippet: order.deliveryAddress,
          ),
          icon: BitmapDescriptor.defaultMarkerWithHue(BitmapDescriptor.hueRed),
        ));
      }
    }

    setState(() => _markers = markers);
  }

  LatLng get _initialCameraPosition {
    if (_currentPosition != null) {
      return LatLng(_currentPosition!.latitude, _currentPosition!.longitude);
    }
    // Mặc định: Trung tâm TP.HCM
    return const LatLng(10.7769, 106.7009);
  }

  Future<void> _openGoogleMapsNavigation(double destLat, double destLng) async {
    final uri = Uri.parse(
      'google.navigation:q=$destLat,$destLng&mode=d',
    );
    final webUri = Uri.parse(
      'https://www.google.com/maps/dir/?api=1&destination=$destLat,$destLng&travelmode=driving',
    );

    if (await canLaunchUrl(uri)) {
      await launchUrl(uri);
    } else if (await canLaunchUrl(webUri)) {
      await launchUrl(webUri, mode: LaunchMode.externalApplication);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Bản Đồ & Dẫn Đường'),
        actions: [
          if (widget.order != null)
            IconButton(
              icon: const Icon(Icons.my_location_rounded),
              onPressed: () {
                if (_currentPosition != null) {
                  _mapController?.animateCamera(
                    CameraUpdate.newLatLngZoom(
                      LatLng(
                          _currentPosition!.latitude,
                          _currentPosition!.longitude),
                      15,
                    ),
                  );
                }
              },
            ),
        ],
      ),
      body: Stack(
        children: [
          if (_isLoading)
            const Center(
              child: CircularProgressIndicator(
                  color: Color(AppConstants.primaryColor)),
            )
          else
            GoogleMap(
              onMapCreated: (controller) {
                _mapController = controller;
                // Fit camera để hiển thị tất cả markers
                if (_markers.length > 1) {
                  Future.delayed(const Duration(milliseconds: 500), () {
                    _fitBounds();
                  });
                }
              },
              initialCameraPosition: CameraPosition(
                target: _initialCameraPosition,
                zoom: 14,
              ),
              markers: _markers,
              polylines: _polylines,
              myLocationEnabled: true,
              myLocationButtonEnabled: false,
              zoomControlsEnabled: true,
              mapType: MapType.normal,
            ),

          // Panel thông tin đơn hàng
          if (widget.order != null)
            Positioned(
              bottom: 0,
              left: 0,
              right: 0,
              child: _buildOrderPanel(),
            ),
        ],
      ),
    );
  }

  void _fitBounds() {
    if (_markers.isEmpty || _mapController == null) return;

    double minLat = 90, maxLat = -90, minLng = 180, maxLng = -180;
    for (final marker in _markers) {
      minLat = marker.position.latitude < minLat
          ? marker.position.latitude
          : minLat;
      maxLat = marker.position.latitude > maxLat
          ? marker.position.latitude
          : maxLat;
      minLng = marker.position.longitude < minLng
          ? marker.position.longitude
          : minLng;
      maxLng = marker.position.longitude > maxLng
          ? marker.position.longitude
          : maxLng;
    }

    _mapController!.animateCamera(
      CameraUpdate.newLatLngBounds(
        LatLngBounds(
          southwest: LatLng(minLat - 0.01, minLng - 0.01),
          northeast: LatLng(maxLat + 0.01, maxLng + 0.01),
        ),
        80,
      ),
    );
  }

  Widget _buildOrderPanel() {
    final order = widget.order!;
    final status = order.status;

    // Xác định điểm đến tiếp theo
    final bool goToRestaurant = status == OrderStatus.accepted;
    final double? destLat =
        goToRestaurant ? order.restaurantLat : order.deliveryLat;
    final double? destLng =
        goToRestaurant ? order.restaurantLng : order.deliveryLng;
    final String destName =
        goToRestaurant ? (order.restaurantName ?? 'Nhà hàng') : order.customerName;
    final String destAddress =
        goToRestaurant ? order.pickupAddress : order.deliveryAddress;

    return Container(
      padding: const EdgeInsets.all(16),
      decoration: const BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
        boxShadow: [
          BoxShadow(color: Colors.black26, blurRadius: 10),
        ],
      ),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          // Handle
          Center(
            child: Container(
              width: 40,
              height: 4,
              decoration: BoxDecoration(
                color: Colors.grey.shade300,
                borderRadius: BorderRadius.circular(2),
              ),
            ),
          ),
          const SizedBox(height: 12),

          // Điểm đến
          Row(
            children: [
              Container(
                padding: const EdgeInsets.all(8),
                decoration: BoxDecoration(
                  color: const Color(AppConstants.primaryColor).withOpacity(0.1),
                  borderRadius: BorderRadius.circular(8),
                ),
                child: Icon(
                  goToRestaurant
                      ? Icons.storefront_rounded
                      : Icons.location_on_rounded,
                  color: const Color(AppConstants.primaryColor),
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      goToRestaurant
                          ? '📍 Đến lấy hàng tại'
                          : '📍 Giao hàng đến',
                      style: const TextStyle(color: Colors.grey, fontSize: 12),
                    ),
                    Text(
                      destName,
                      style: const TextStyle(
                          fontWeight: FontWeight.bold, fontSize: 15),
                    ),
                    Text(
                      destAddress,
                      style:
                          const TextStyle(color: Colors.grey, fontSize: 12),
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                    ),
                  ],
                ),
              ),
            ],
          ),

          const SizedBox(height: 16),

          // Nút điều hướng
          if (destLat != null && destLng != null)
            SizedBox(
              width: double.infinity,
              child: ElevatedButton.icon(
                onPressed: () =>
                    _openGoogleMapsNavigation(destLat, destLng),
                icon: const Icon(Icons.navigation_rounded),
                label: const Text('Mở Google Maps để dẫn đường'),
                style: ElevatedButton.styleFrom(
                  padding: const EdgeInsets.symmetric(vertical: 14),
                ),
              ),
            )
          else
            const Text(
              'Không có tọa độ. Liên hệ khách hàng để lấy địa chỉ.',
              style: TextStyle(color: Colors.grey, fontSize: 13),
            ),
        ],
      ),
    );
  }

  @override
  void dispose() {
    _mapController?.dispose();
    super.dispose();
  }
}
