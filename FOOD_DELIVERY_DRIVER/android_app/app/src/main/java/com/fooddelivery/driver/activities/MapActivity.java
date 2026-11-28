package com.fooddelivery.driver.activities;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.fooddelivery.driver.R;
import com.fooddelivery.driver.map.AppMap;
import com.fooddelivery.driver.map.AppMapLoader;
import com.fooddelivery.driver.models.Driver;
import com.fooddelivery.driver.models.Order;
import com.fooddelivery.driver.network.RouteService;
import com.fooddelivery.driver.utils.Constants;
import com.fooddelivery.driver.utils.NavigationUtils;
import com.fooddelivery.driver.utils.SessionManager;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import java.text.NumberFormat;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Bản đồ ngay trong app: vị trí tài xế, quán, khách và đường đi tới điểm đến.
 * Dùng Google Maps nếu có API key, chưa có thì dùng OpenStreetMap.
 *  - Chặng "restaurant": từ vị trí tài xế tới quán  (nút "Tôi đã đến quán")
 *  - Chặng "customer"  : từ vị trí tài xế tới khách (nút "Xác nhận giao hàng")
 * Bấm nút bước tiếp theo sẽ trả kết quả về OrderDetailActivity để xử lý.
 */
public class MapActivity extends AppCompatActivity {
    public static final String EXTRA_ORDER = "order";
    public static final String EXTRA_LEG = "leg";
    public static final String EXTRA_SHOW_STEP_ACTION = "show_step_action";
    public static final String EXTRA_STEP_ACTION = "step_action";

    public static final String LEG_RESTAURANT = "restaurant";
    public static final String LEG_CUSTOMER = "customer";

    public static final String ACTION_ARRIVED = "arrived";
    public static final String ACTION_DELIVER = "deliver";

    private Order order;
    private String leg;
    private AppMap appMap;
    private LatLng destination;
    private String destinationAddress;

    private TextView tvRouteInfo;
    private View layoutTopInfo, cardOrderInfo;
    private MaterialButton btnStepAction, btnNavigate;
    private final CancellationTokenSource locationCancel = new CancellationTokenSource();

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (hasLocationPermission()) {
                    startLocationAndRoute();
                } else {
                    tvRouteInfo.setText("📍 Chưa cấp quyền vị trí nên chỉ hiện điểm đến");
                    Toast.makeText(this, "Cần quyền vị trí để vẽ đường đi từ chỗ bạn", Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map);

        order = (Order) getIntent().getSerializableExtra(EXTRA_ORDER);
        leg = getIntent().getStringExtra(EXTRA_LEG);
        if (leg == null) leg = defaultLegFor(order);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        TextView tvTitle = findViewById(R.id.tvMapDestTitle);
        TextView tvName = findViewById(R.id.tvMapDestName);
        TextView tvAddr = findViewById(R.id.tvMapDestAddress);
        TextView tvAttribution = findViewById(R.id.tvMapAttribution);
        tvRouteInfo = findViewById(R.id.tvRouteInfo);
        layoutTopInfo = findViewById(R.id.layoutTopInfo);
        cardOrderInfo = findViewById(R.id.cardOrderInfo);
        btnStepAction = findViewById(R.id.btnStepAction);
        btnNavigate = findViewById(R.id.btnNavigate);

        if (order != null) {
            if (LEG_RESTAURANT.equals(leg)) {
                toolbar.setTitle("Đường tới quán");
                tvTitle.setText("🏪 Điểm lấy hàng");
                tvName.setText(order.getRestaurantName());
                destinationAddress = order.getPickupAddress();
                destination = toLatLng(order.getPickupPointLat(), order.getPickupPointLng());
            } else {
                toolbar.setTitle("Đường tới khách");
                tvTitle.setText("👤 Điểm giao hàng");
                tvName.setText(order.getCustomerName() + " • " + order.getCustomerPhone());
                destinationAddress = order.getDeliveryAddress();
                destination = toLatLng(order.getDeliveryLat(), order.getDeliveryLng());
            }
            tvAddr.setText(destinationAddress);
        }

        setupStepAction(getIntent().getBooleanExtra(EXTRA_SHOW_STEP_ACTION, false));

        // Tuỳ chọn: dẫn đường bằng giọng nói trong app Google Maps
        btnNavigate.setOnClickListener(v -> NavigationUtils.openDirections(this,
                destination != null ? destination.latitude : null,
                destination != null ? destination.longitude : null,
                destinationAddress, getVehicleType()));

        AppMapLoader.load(this, getSupportFragmentManager(), findViewById(R.id.mapContainer), map -> {
            appMap = map;
            tvAttribution.setVisibility(map.isGoogle() ? View.GONE : View.VISIBLE);
            onMapReady();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (appMap != null) appMap.onResume();
    }

    @Override
    protected void onPause() {
        if (appMap != null) appMap.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        locationCancel.cancel();
        if (appMap != null) appMap.onDestroy();
        super.onDestroy();
    }

    /** Nút bước tiếp theo, chỉ hiện khi mở từ màn hình chi tiết đơn */
    private void setupStepAction(boolean show) {
        btnStepAction.setVisibility(View.GONE);
        if (!show || order == null) return;

        if (LEG_RESTAURANT.equals(leg)
                && Constants.STATUS_ACCEPTED.equals(order.getStatus())
                && !order.hasArrivedAtRestaurant()) {
            btnStepAction.setVisibility(View.VISIBLE);
            btnStepAction.setText("TÔI ĐÃ ĐẾN QUÁN");
            btnStepAction.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle("Bạn đã đến quán?")
                    .setMessage("Xác nhận bạn đã đến " + order.getRestaurantName()
                            + ".\nSau đó chờ quán làm món, kiểm tra đủ món và chụp ảnh.")
                    .setPositiveButton("Đã đến", (d, w) -> finishWithAction(ACTION_ARRIVED))
                    .setNegativeButton("Chưa", null)
                    .show());
        } else if (LEG_CUSTOMER.equals(leg) && Constants.STATUS_DELIVERING.equals(order.getStatus())) {
            btnStepAction.setVisibility(View.VISIBLE);
            btnStepAction.setText("ĐÃ ĐẾN NƠI – XÁC NHẬN GIAO HÀNG");
            btnStepAction.setOnClickListener(v -> finishWithAction(ACTION_DELIVER));
        }
    }

    private void finishWithAction(String action) {
        setResult(RESULT_OK, new Intent().putExtra(EXTRA_STEP_ACTION, action));
        finish();
    }

    // ================== BẢN ĐỒ ==================

    private void onMapReady() {
        addMarkers();
        applyMapPadding();
        if (destination != null) {
            appMap.moveCamera(destination, 15f);
        } else {
            tvRouteInfo.setText("⚠️ Đơn hàng không có toạ độ điểm đến");
        }

        if (hasLocationPermission()) {
            startLocationAndRoute();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }

    private void addMarkers() {
        if (order == null) return;
        LatLng restaurant = toLatLng(order.getPickupPointLat(), order.getPickupPointLng());
        LatLng customer = toLatLng(order.getDeliveryLat(), order.getDeliveryLng());
        if (restaurant != null) {
            appMap.addMarker(restaurant, "🏪 " + order.getRestaurantName(), order.getPickupAddress(),
                    AppMap.MARKER_RESTAURANT, null, LEG_RESTAURANT.equals(leg));
        }
        if (customer != null) {
            appMap.addMarker(customer, "👤 " + order.getCustomerName(), order.getDeliveryAddress(),
                    AppMap.MARKER_CUSTOMER, null, LEG_CUSTOMER.equals(leg));
        }
    }

    /** Chừa chỗ cho thẻ phía trên/dưới để đường đi không bị che */
    private void applyMapPadding() {
        cardOrderInfo.post(() -> {
            if (appMap == null) return;
            appMap.setPadding(layoutTopInfo.getHeight(), cardOrderInfo.getHeight() + dp(14));
        });
    }

    // ================== VỊ TRÍ & ĐƯỜNG ĐI ==================

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    private void startLocationAndRoute() {
        if (appMap == null) return;
        appMap.enableMyLocation(); // chấm vị trí tài xế
        tvRouteInfo.setText("📍 Đang lấy vị trí của bạn...");

        FusedLocationProviderClient fused = LocationServices.getFusedLocationProviderClient(this);
        fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, locationCancel.getToken())
                .addOnSuccessListener(this, location -> {
                    if (location != null) onDriverLocation(location);
                    else useLastKnownLocation(fused);
                })
                .addOnFailureListener(this, e -> useLastKnownLocation(fused));
    }

    @SuppressLint("MissingPermission")
    private void useLastKnownLocation(FusedLocationProviderClient fused) {
        fused.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        onDriverLocation(location);
                    } else {
                        tvRouteInfo.setText("⚠️ Không lấy được vị trí hiện tại. Hãy bật GPS rồi mở lại.");
                    }
                })
                .addOnFailureListener(this, e ->
                        tvRouteInfo.setText("⚠️ Không lấy được vị trí hiện tại. Hãy bật GPS rồi mở lại."));
    }

    private void onDriverLocation(Location location) {
        if (destination == null) return;
        LatLng origin = new LatLng(location.getLatitude(), location.getLongitude());
        tvRouteInfo.setText("🧭 Đang tìm đường...");

        RouteService.fetchRoute(this, origin, destination, getVehicleType(), new RouteService.RouteCallback() {
            @Override
            public void onRoute(RouteService.RouteResult route) {
                if (isFinishing() || isDestroyed() || appMap == null) return;
                appMap.drawRoute(route.points, false);
                tvRouteInfo.setText(vehicleIcon() + " " + formatDistance(route.distanceMeters)
                        + "  •  khoảng " + formatDuration(route.durationSeconds));
                appMap.fitBounds(route.points, dp(48));
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed() || appMap == null) return;
                // Không lấy được đường đi: nối thẳng 2 điểm (nét đứt) để vẫn thấy hướng đi
                List<LatLng> straight = Arrays.asList(origin, destination);
                appMap.drawRoute(straight, true);
                float[] meters = new float[1];
                Location.distanceBetween(origin.latitude, origin.longitude,
                        destination.latitude, destination.longitude, meters);
                tvRouteInfo.setText("⚠️ " + message + "\nĐường chim bay: " + formatDistance(Math.round(meters[0])));
                appMap.fitBounds(straight, dp(48));
            }
        });
    }

    // ================== TIỆN ÍCH ==================

    /** Đơn chưa lấy món -> chỉ đường tới quán; đã lấy món -> chỉ đường tới khách */
    public static String defaultLegFor(Order order) {
        if (order == null) return LEG_RESTAURANT;
        String status = order.getStatus();
        if (Constants.STATUS_PENDING.equals(status) || Constants.STATUS_ACCEPTED.equals(status)) {
            return LEG_RESTAURANT;
        }
        return LEG_CUSTOMER;
    }

    private String getVehicleType() {
        Driver driver = new SessionManager(this).getDriver();
        return driver != null ? driver.getVehicleType() : "motorbike";
    }

    private String vehicleIcon() {
        String type = getVehicleType();
        if ("car".equals(type)) return "🚗";
        if ("bicycle".equals(type)) return "🚲";
        return "🛵";
    }

    private static LatLng toLatLng(Double lat, Double lng) {
        if (lat == null || lng == null || (lat == 0 && lng == 0)) return null;
        return new LatLng(lat, lng);
    }

    private static String formatDistance(int meters) {
        if (meters < 1000) return meters + " m";
        NumberFormat nf = NumberFormat.getNumberInstance(new Locale("vi", "VN"));
        nf.setMaximumFractionDigits(1);
        return nf.format(meters / 1000.0) + " km";
    }

    private static String formatDuration(int seconds) {
        int minutes = Math.max(1, Math.round(seconds / 60f));
        if (minutes < 60) return minutes + " phút";
        return (minutes / 60) + " giờ " + (minutes % 60) + " phút";
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
