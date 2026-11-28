package com.fooddelivery.driver.fragments;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.fooddelivery.driver.R;
import com.fooddelivery.driver.activities.OrderDetailActivity;
import com.fooddelivery.driver.adapters.OrderAdapter;
import com.fooddelivery.driver.map.AppMap;
import com.fooddelivery.driver.map.AppMapLoader;
import com.fooddelivery.driver.models.ApiResponse;
import com.fooddelivery.driver.models.Order;
import com.fooddelivery.driver.network.RetrofitClient;
import com.fooddelivery.driver.utils.ApiUtils;
import com.fooddelivery.driver.utils.FormatUtils;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.material.chip.ChipGroup;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Màn hình chính sau khi đăng nhập:
 *  - Bản đồ (Google Maps nếu có key, chưa có thì OpenStreetMap) + vị trí tài xế + vòng tròn bán kính quét
 *  - Tự quét đơn chờ nhận trong bán kính 5km / 10km quanh tài xế, 20 giây quét lại 1 lần
 *  - Danh sách đơn gần nhất trước, bấm "Nhận đơn" là mở bản đồ đường tới quán
 */
public class MapFragment extends Fragment {
    private static final long SCAN_INTERVAL_MS = 20_000;
    private static final LatLng DEFAULT_CENTER = new LatLng(10.7769, 106.7009); // TP.HCM

    private AppMap appMap;
    private TextView tvScanStatus, tvNearbyTitle, tvEmptyNearby, tvActiveOrder;
    private View cardActiveOrder;
    private OrderAdapter adapter;
    private final List<Order> nearbyOrders = new ArrayList<>();
    private LatLng driverLocation;
    private double radiusKm = 5;
    private boolean screenVisible;
    private boolean permissionAsked;
    private boolean cameraFitted;
    private Order activeOrder;
    private FusedLocationProviderClient fusedClient;
    private CancellationTokenSource locationCancel;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable scanRunnable = this::scanNow;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (!isAdded()) return;
                if (hasLocationPermission()) {
                    if (appMap != null) appMap.enableMyLocation();
                    scanNow();
                } else {
                    tvScanStatus.setText("📍 Cần cấp quyền vị trí để quét đơn gần bạn");
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        tvScanStatus = view.findViewById(R.id.tvScanStatus);
        tvNearbyTitle = view.findViewById(R.id.tvNearbyTitle);
        tvEmptyNearby = view.findViewById(R.id.tvEmptyNearby);
        tvActiveOrder = view.findViewById(R.id.tvActiveOrder);
        cardActiveOrder = view.findViewById(R.id.cardActiveOrder);
        TextView tvAttribution = view.findViewById(R.id.tvMapAttribution);
        ChipGroup chipGroupRadius = view.findViewById(R.id.chipGroupRadius);
        RecyclerView rvNearbyOrders = view.findViewById(R.id.rvNearbyOrders);

        fusedClient = LocationServices.getFusedLocationProviderClient(requireContext());

        rvNearbyOrders.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new OrderAdapter(requireContext(), nearbyOrders, true, new OrderAdapter.OnOrderActionListener() {
            @Override public void onOrderClick(Order order) { openOrderDetail(order.getId(), false); }
            @Override public void onAcceptClick(Order order) { acceptOrder(order); }
            @Override public void onRejectClick(Order order) { rejectOrder(order); }
        });
        rvNearbyOrders.setAdapter(adapter);

        chipGroupRadius.setOnCheckedStateChangeListener((group, checkedIds) -> {
            radiusKm = checkedIds.contains(R.id.chip10km) ? 10 : 5;
            cameraFitted = false;
            updateRadiusCircle();
            scanNow();
        });

        cardActiveOrder.setOnClickListener(v -> {
            if (activeOrder != null) openOrderDetail(activeOrder.getId(), false);
        });

        AppMapLoader.load(requireContext(), getChildFragmentManager(), view.findViewById(R.id.mapContainer), map -> {
            if (!isAdded()) return;
            appMap = map;
            tvAttribution.setVisibility(map.isGoogle() ? View.GONE : View.VISIBLE);
            appMap.moveCamera(driverLocation != null ? driverLocation : DEFAULT_CENTER, 13f);
            appMap.setOnMarkerInfoClickListener(tag -> {
                if (tag instanceof Order) openOrderDetail(((Order) tag).getId(), false);
            });
            if (hasLocationPermission()) appMap.enableMyLocation();
            if (screenVisible) appMap.onResume();
            updateRadiusCircle();
            renderMarkers();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        screenVisible = true;
        if (appMap != null) appMap.onResume();
        loadActiveOrders();
        if (hasLocationPermission()) {
            scanNow();
        } else if (!permissionAsked) {
            permissionAsked = true;
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
        } else {
            tvScanStatus.setText("📍 Cần cấp quyền vị trí để quét đơn gần bạn");
        }
    }

    @Override
    public void onPause() {
        // Rời màn hình thì dừng quét để tiết kiệm pin và mạng
        screenVisible = false;
        handler.removeCallbacks(scanRunnable);
        if (locationCancel != null) locationCancel.cancel();
        if (appMap != null) appMap.onPause();
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        if (appMap != null) appMap.onDestroy();
        appMap = null;
        super.onDestroyView();
    }

    // ================== BẢN ĐỒ ==================

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    /** Vòng tròn bán kính quét quanh vị trí tài xế */
    private void updateRadiusCircle() {
        if (appMap == null || driverLocation == null) return;
        appMap.drawCircle(driverLocation, radiusKm * 1000);
        if (!cameraFitted) {
            cameraFitted = true;
            double dLat = radiusKm / 111.0;
            double dLng = radiusKm / (111.0 * Math.cos(Math.toRadians(driverLocation.latitude)));
            appMap.fitBounds(Arrays.asList(
                    new LatLng(driverLocation.latitude - dLat, driverLocation.longitude - dLng),
                    new LatLng(driverLocation.latitude + dLat, driverLocation.longitude + dLng)), 24);
        }
    }

    /** Ghim cam cho từng quán có đơn chờ nhận */
    private void renderMarkers() {
        if (appMap == null) return;
        appMap.clearMarkers();
        for (Order order : nearbyOrders) {
            Double lat = order.getPickupPointLat();
            Double lng = order.getPickupPointLng();
            if (lat == null || lng == null) continue;
            String snippet = "Phí giao " + FormatUtils.formatCurrency(order.getDeliveryFee());
            if (order.getDistanceKm() != null) {
                snippet = "Cách bạn " + FormatUtils.formatDistanceKm(order.getDistanceKm()) + " • " + snippet;
            }
            appMap.addMarker(new LatLng(lat, lng), "🏪 " + order.getRestaurantName(), snippet,
                    AppMap.MARKER_RESTAURANT, order, false);
        }
    }

    // ================== QUÉT ĐƠN ==================

    @SuppressLint("MissingPermission")
    private void scanNow() {
        handler.removeCallbacks(scanRunnable);
        if (!isAdded() || !hasLocationPermission()) return;
        tvScanStatus.setText("📡 Đang quét đơn trong bán kính " + radiusLabel() + "...");

        if (locationCancel != null) locationCancel.cancel();
        locationCancel = new CancellationTokenSource();
        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, locationCancel.getToken())
                .addOnSuccessListener(location -> {
                    if (!isAdded()) return;
                    if (location != null) onDriverLocation(location);
                    else useLastKnownLocation();
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) useLastKnownLocation();
                });
    }

    @SuppressLint("MissingPermission")
    private void useLastKnownLocation() {
        fusedClient.getLastLocation().addOnSuccessListener(location -> {
            if (!isAdded()) return;
            if (location != null) {
                onDriverLocation(location);
            } else {
                tvScanStatus.setText("⚠️ Chưa lấy được vị trí. Hãy bật GPS / định vị rồi đợi một chút.");
                scheduleNextScan();
            }
        });
    }

    private void onDriverLocation(Location location) {
        driverLocation = new LatLng(location.getLatitude(), location.getLongitude());
        updateRadiusCircle();
        fetchNearbyOrders(driverLocation, radiusKm);
    }

    private void fetchNearbyOrders(LatLng origin, double radius) {
        RetrofitClient.getApiService(requireContext())
                .getNearbyOrders(origin.latitude, origin.longitude, radius)
                .enqueue(new Callback<ApiResponse<JsonObject>>() {
                    @Override
                    public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                        if (!isAdded()) return;
                        if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            Type type = new TypeToken<List<Order>>() {}.getType();
                            List<Order> loaded = new Gson().fromJson(response.body().getData().get("orders"), type);
                            showOrders(keepWithinRadius(loaded, origin, radius));
                        } else {
                            tvScanStatus.setText("⚠️ " + ApiUtils.getErrorMessage(response, "Không tải được danh sách đơn"));
                        }
                        scheduleNextScan();
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                        if (!isAdded()) return;
                        tvScanStatus.setText("⚠️ Không kết nối được server, sẽ thử lại sau 20 giây");
                        scheduleNextScan();
                    }
                });
    }

    /** Tính khoảng cách (nếu server chưa trả về), chỉ giữ đơn trong bán kính, gần nhất trước */
    private List<Order> keepWithinRadius(List<Order> orders, LatLng origin, double radius) {
        List<Order> result = new ArrayList<>();
        if (orders == null) return result;
        for (Order order : orders) {
            if (order.getDistanceKm() == null) {
                Double lat = order.getPickupPointLat();
                Double lng = order.getPickupPointLng();
                if (lat == null || lng == null) continue;
                float[] meters = new float[1];
                Location.distanceBetween(origin.latitude, origin.longitude, lat, lng, meters);
                order.setDistanceKm(meters[0] / 1000.0);
            }
            if (order.getDistanceKm() <= radius) result.add(order);
        }
        result.sort((a, b) -> Double.compare(a.getDistanceKm(), b.getDistanceKm()));
        return result;
    }

    private void showOrders(List<Order> orders) {
        nearbyOrders.clear();
        nearbyOrders.addAll(orders);
        adapter.notifyDataSetChanged();
        renderMarkers();

        String time = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
        tvScanStatus.setText("📡 " + orders.size() + " đơn trong bán kính " + radiusLabel()
                + " • quét lúc " + time);
        tvNearbyTitle.setText("🛵 Đơn gần bạn (" + orders.size() + ")");

        if (orders.isEmpty()) {
            tvEmptyNearby.setVisibility(View.VISIBLE);
            tvEmptyNearby.setText("Chưa có đơn nào trong bán kính " + radiusLabel() + ".\n"
                    + (radiusKm < 10 ? "Thử chọn bán kính 10 km. " : "")
                    + "App tự quét lại sau 20 giây.");
        } else {
            tvEmptyNearby.setVisibility(View.GONE);
        }
    }

    private void scheduleNextScan() {
        handler.removeCallbacks(scanRunnable);
        if (screenVisible) handler.postDelayed(scanRunnable, SCAN_INTERVAL_MS);
    }

    private String radiusLabel() {
        return (int) radiusKm + " km";
    }

    // ================== NHẬN / TỪ CHỐI ĐƠN ==================

    private void acceptOrder(Order order) {
        RetrofitClient.getApiService(requireContext()).acceptOrder(order.getId()).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                if (!isAdded()) return;
                if (response.isSuccessful()) {
                    Toast.makeText(requireContext(), "Đã nhận đơn #" + order.getOrderCode(), Toast.LENGTH_SHORT).show();
                    // Mở chi tiết đơn, màn hình đó tự mở bản đồ đường tới quán
                    openOrderDetail(order.getId(), true);
                } else {
                    Toast.makeText(requireContext(),
                            ApiUtils.getErrorMessage(response, "Đơn đã có tài xế khác nhận"), Toast.LENGTH_SHORT).show();
                    scanNow();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                if (isAdded()) Toast.makeText(requireContext(), "Lỗi kết nối", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void rejectOrder(Order order) {
        JsonObject body = new JsonObject();
        body.addProperty("reason", "Tài xế từ chối");
        RetrofitClient.getApiService(requireContext()).rejectOrder(order.getId(), body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                if (!isAdded()) return;
                nearbyOrders.remove(order);
                showOrders(new ArrayList<>(nearbyOrders));
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                if (isAdded()) Toast.makeText(requireContext(), "Lỗi kết nối", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** Thẻ nhắc tài xế đang có đơn chưa giao xong */
    private void loadActiveOrders() {
        RetrofitClient.getApiService(requireContext()).getMyActiveOrders().enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                if (!isAdded()) return;
                activeOrder = null;
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Type type = new TypeToken<List<Order>>() {}.getType();
                    List<Order> list = new Gson().fromJson(response.body().getData().get("orders"), type);
                    if (list != null && !list.isEmpty()) {
                        activeOrder = list.get(0);
                        tvActiveOrder.setText("📦 Bạn đang có " + list.size() + " đơn chưa giao xong • #"
                                + activeOrder.getOrderCode() + " (" + FormatUtils.getStatusVietnamese(
                                FormatUtils.getDisplayStatus(activeOrder)) + ") – bấm để tiếp tục");
                    }
                }
                cardActiveOrder.setVisibility(activeOrder != null ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {}
        });
    }

    private void openOrderDetail(int orderId, boolean autoNavigate) {
        Intent intent = new Intent(requireContext(), OrderDetailActivity.class);
        intent.putExtra("order_id", orderId);
        intent.putExtra(OrderDetailActivity.EXTRA_AUTO_NAVIGATE, autoNavigate);
        startActivity(intent);
    }
}
