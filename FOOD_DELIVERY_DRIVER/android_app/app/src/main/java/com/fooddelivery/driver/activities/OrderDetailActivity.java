package com.fooddelivery.driver.activities;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.fooddelivery.driver.R;
import com.fooddelivery.driver.adapters.OrderHistoryAdapter;
import com.fooddelivery.driver.adapters.OrderItemAdapter;
import com.fooddelivery.driver.models.ApiResponse;
import com.fooddelivery.driver.models.Order;
import com.fooddelivery.driver.models.OrderHistory;
import com.fooddelivery.driver.models.OrderItem;
import com.fooddelivery.driver.network.RetrofitClient;
import com.fooddelivery.driver.utils.ApiUtils;
import com.fooddelivery.driver.utils.Constants;
import com.fooddelivery.driver.utils.FormatUtils;
import com.github.dhaval2404.imagepicker.ImagePicker;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.lang.reflect.Type;
import java.util.List;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Chi tiết đơn hàng + quy trình giao hàng của tài xế:
 *  1. Nhận đơn                      -> tự mở bản đồ trong app, vẽ đường tới quán
 *  2. "Tôi đã đến quán"             -> chờ quán làm món
 *  3. Chụp ảnh món + "Đã đủ món"    -> tự mở bản đồ trong app, vẽ đường tới chỗ giao hàng
 *  4. "Xác nhận đã giao hàng"       -> màn hình DeliveryConfirmActivity
 */
public class OrderDetailActivity extends AppCompatActivity {
    /** true = vừa vào màn hình là mở bản đồ đường tới quán (dùng ngay sau khi nhận đơn) */
    public static final String EXTRA_AUTO_NAVIGATE = "auto_navigate";
    private static final String STATE_PICKUP_PHOTO = "pickup_photo_path";
    private static final String STATE_PENDING_MAP_LEG = "pending_map_leg";

    private int orderId;
    private Order currentOrder;
    private List<OrderItem> currentItems;
    /** Chặng bản đồ cần mở sau khi tải xong đơn (null = không mở) */
    private String pendingMapLeg;
    private boolean busy;
    private File pickupPhotoFile; // ảnh món ăn vừa chụp, chưa gửi lên server

    private TextView tvStatus, tvCreatedAt, tvRestaurantName, tvPickupAddress,
            tvCustomerName, tvDeliveryAddress, tvOrderNote, tvDeliveryFee, tvTotalAmount,
            tvPickupTitle, tvPickupHint;
    private ImageView ivPickupPhoto;
    private MaterialCardView cardPickup;
    private RecyclerView rvItems, rvHistory;
    private View layoutBottomActions;
    private MaterialButton btnAction, btnNavigate, btnTakePickupPhoto,
            btnCallRestaurant, btnCallCustomer, btnOpenMap;

    private final ActivityResultLauncher<Intent> pickupPhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (uri != null && uri.getPath() != null) {
                        pickupPhotoFile = new File(uri.getPath());
                        updateActionUi();
                    }
                } else if (result.getResultCode() != Activity.RESULT_CANCELED) {
                    Toast.makeText(this, "Không chụp được ảnh, vui lòng thử lại", Toast.LENGTH_SHORT).show();
                }
            });

    /** Kết quả từ màn hình bản đồ: tài xế bấm "Tôi đã đến quán" hoặc "Xác nhận giao hàng" ngay trên bản đồ */
    private final ActivityResultLauncher<Intent> mapLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != Activity.RESULT_OK || result.getData() == null) return;
                String action = result.getData().getStringExtra(MapActivity.EXTRA_STEP_ACTION);
                if (MapActivity.ACTION_ARRIVED.equals(action)) {
                    sendArrived();
                } else if (MapActivity.ACTION_DELIVER.equals(action)) {
                    openDeliveryConfirm();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_detail);

        orderId = getIntent().getIntExtra("order_id", 0);
        if (savedInstanceState == null) {
            if (getIntent().getBooleanExtra(EXTRA_AUTO_NAVIGATE, false)) pendingMapLeg = MapActivity.LEG_RESTAURANT;
        } else {
            pendingMapLeg = savedInstanceState.getString(STATE_PENDING_MAP_LEG);
            String photoPath = savedInstanceState.getString(STATE_PICKUP_PHOTO);
            if (photoPath != null) pickupPhotoFile = new File(photoPath);
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvStatus = findViewById(R.id.tvStatus);
        tvCreatedAt = findViewById(R.id.tvCreatedAt);
        tvRestaurantName = findViewById(R.id.tvRestaurantName);
        tvPickupAddress = findViewById(R.id.tvPickupAddress);
        tvCustomerName = findViewById(R.id.tvCustomerName);
        tvDeliveryAddress = findViewById(R.id.tvDeliveryAddress);
        tvOrderNote = findViewById(R.id.tvOrderNote);
        tvDeliveryFee = findViewById(R.id.tvDeliveryFee);
        tvTotalAmount = findViewById(R.id.tvTotalAmount);
        tvPickupTitle = findViewById(R.id.tvPickupTitle);
        tvPickupHint = findViewById(R.id.tvPickupHint);
        ivPickupPhoto = findViewById(R.id.ivPickupPhoto);
        cardPickup = findViewById(R.id.cardPickup);
        rvItems = findViewById(R.id.rvItems);
        rvHistory = findViewById(R.id.rvHistory);
        layoutBottomActions = findViewById(R.id.layoutBottomActions);
        btnAction = findViewById(R.id.btnAction);
        btnNavigate = findViewById(R.id.btnNavigate);
        btnTakePickupPhoto = findViewById(R.id.btnTakePickupPhoto);
        btnCallRestaurant = findViewById(R.id.btnCallRestaurant);
        btnCallCustomer = findViewById(R.id.btnCallCustomer);
        btnOpenMap = findViewById(R.id.btnOpenMap);

        rvItems.setLayoutManager(new LinearLayoutManager(this));
        rvHistory.setLayoutManager(new LinearLayoutManager(this));

        btnTakePickupPhoto.setOnClickListener(v -> launchPickupCamera());
        // Dữ liệu được tải ở onResume: chạy khi mới mở và cả khi quay lại từ Google Maps
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (orderId > 0) loadOrderDetail();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_PENDING_MAP_LEG, pendingMapLeg);
        if (pickupPhotoFile != null) outState.putString(STATE_PICKUP_PHOTO, pickupPhotoFile.getAbsolutePath());
    }

    // ================== TẢI & HIỂN THỊ ĐƠN ==================

    private void loadOrderDetail() {
        RetrofitClient.getApiService(this).getOrderById(orderId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                if (isFinishing()) return;
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    Gson gson = new Gson();
                    Order order = gson.fromJson(data.get("order"), Order.class);

                    Type itemListType = new TypeToken<List<OrderItem>>() {}.getType();
                    List<OrderItem> items = gson.fromJson(data.get("items"), itemListType);

                    Type histListType = new TypeToken<List<OrderHistory>>() {}.getType();
                    List<OrderHistory> histories = gson.fromJson(data.get("history"), histListType);

                    bindOrder(order, items, histories);
                } else {
                    Toast.makeText(OrderDetailActivity.this,
                            ApiUtils.getErrorMessage(response, "Lỗi tải chi tiết đơn"), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                if (!isFinishing()) {
                    Toast.makeText(OrderDetailActivity.this, "Lỗi tải chi tiết đơn", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void bindOrder(Order order, List<OrderItem> items, List<OrderHistory> histories) {
        currentOrder = order;
        currentItems = items;

        tvStatus.setText(FormatUtils.getStatusVietnamese(FormatUtils.getDisplayStatus(order)));
        tvCreatedAt.setText("Tạo lúc: " + FormatUtils.formatDateTime(order.getCreatedAt()));
        tvRestaurantName.setText(order.getRestaurantName());
        tvPickupAddress.setText(order.getPickupAddress());
        tvCustomerName.setText(order.getCustomerName() + " • " + order.getCustomerPhone());
        tvDeliveryAddress.setText(order.getDeliveryAddress());
        tvDeliveryFee.setText("Phí giao hàng: " + FormatUtils.formatCurrency(order.getDeliveryFee()));
        tvTotalAmount.setText("Tổng thanh toán: " + FormatUtils.formatCurrency(order.getTotalAmount()));

        if (order.getNote() != null && !order.getNote().isEmpty()) {
            tvOrderNote.setVisibility(View.VISIBLE);
            tvOrderNote.setText("Ghi chú: " + order.getNote());
        } else {
            tvOrderNote.setVisibility(View.GONE);
        }

        if (items != null) rvItems.setAdapter(new OrderItemAdapter(items));
        if (histories != null) rvHistory.setAdapter(new OrderHistoryAdapter(this, histories));

        btnCallRestaurant.setOnClickListener(v -> dialPhone(order.getRestaurantPhone()));
        btnCallCustomer.setOnClickListener(v -> dialPhone(order.getCustomerPhone()));
        btnOpenMap.setOnClickListener(v -> openInAppMap(MapActivity.defaultLegFor(order)));

        updateActionUi();

        // Vừa nhận đơn / vừa lấy đủ món -> mở luôn bản đồ trong app (chỉ một lần)
        if (pendingMapLeg != null) {
            String leg = pendingMapLeg;
            pendingMapLeg = null;
            boolean goingToRestaurant = MapActivity.LEG_RESTAURANT.equals(leg)
                    && Constants.STATUS_ACCEPTED.equals(order.getStatus()) && !order.hasArrivedAtRestaurant();
            boolean goingToCustomer = MapActivity.LEG_CUSTOMER.equals(leg)
                    && Constants.STATUS_DELIVERING.equals(order.getStatus());
            if (goingToRestaurant || goingToCustomer) openInAppMap(leg);
        }
    }

    /** Hiện đúng nút / khung ảnh theo bước hiện tại của đơn hàng */
    private void updateActionUi() {
        Order order = currentOrder;
        if (order == null) return;

        btnAction.setVisibility(View.VISIBLE);
        btnNavigate.setVisibility(View.GONE);
        cardPickup.setVisibility(View.GONE);
        btnTakePickupPhoto.setVisibility(View.GONE);
        ivPickupPhoto.setVisibility(View.GONE);

        switch (order.getStatus()) {
            case Constants.STATUS_PENDING:
                btnAction.setText("NHẬN ĐƠN HÀNG NÀY");
                btnAction.setOnClickListener(v -> acceptOrder());
                break;

            case Constants.STATUS_ACCEPTED:
                if (!order.hasArrivedAtRestaurant()) {
                    // Bước 1: đang chạy tới quán
                    showNavigateButton("🗺 BẢN ĐỒ ĐƯỜNG TỚI QUÁN", () -> openInAppMap(MapActivity.LEG_RESTAURANT));
                    btnAction.setText("TÔI ĐÃ ĐẾN QUÁN");
                    btnAction.setOnClickListener(v -> confirmArrived());
                } else {
                    // Bước 2: đang ở quán -> chờ món -> chụp ảnh -> xác nhận đủ món
                    boolean hasPhoto = pickupPhotoFile != null && pickupPhotoFile.exists();
                    cardPickup.setVisibility(View.VISIBLE);
                    tvPickupTitle.setText("📸 Chụp ảnh món ăn tại quán");
                    tvPickupHint.setText(hasPhoto
                            ? "Ảnh đã sẵn sàng. Kiểm tra lại đủ " + describeItems() + " rồi bấm \"Xác nhận đã đủ món\"."
                            : "Chờ quán làm xong, kiểm tra đủ " + describeItems()
                              + " theo danh sách bên dưới rồi chụp ảnh món ăn.");
                    btnTakePickupPhoto.setVisibility(View.VISIBLE);
                    btnTakePickupPhoto.setText(hasPhoto ? "📷 CHỤP LẠI" : "📷 CHỤP ẢNH MÓN ĂN");
                    if (hasPhoto) {
                        ivPickupPhoto.setVisibility(View.VISIBLE);
                        Glide.with(this).load(pickupPhotoFile).centerCrop().into(ivPickupPhoto);
                    }
                    btnAction.setText("XÁC NHẬN ĐÃ ĐỦ MÓN");
                    btnAction.setOnClickListener(v -> confirmPickup());
                }
                break;

            case Constants.STATUS_PICKED_UP:
                // Đơn cũ theo quy trình trước (đã lấy hàng nhưng chưa bấm bắt đầu giao)
                showNavigateButton("🗺 BẢN ĐỒ ĐƯỜNG TỚI KHÁCH", () -> openInAppMap(MapActivity.LEG_CUSTOMER));
                btnAction.setText("BẮT ĐẦU GIAO HÀNG");
                btnAction.setOnClickListener(v -> confirmStatusChange(Constants.STATUS_DELIVERING, "Bắt đầu giao hàng"));
                break;

            case Constants.STATUS_DELIVERING:
                showSavedPickupPhoto(order);
                showNavigateButton("🗺 BẢN ĐỒ ĐƯỜNG TỚI KHÁCH", () -> openInAppMap(MapActivity.LEG_CUSTOMER));
                btnAction.setText("XÁC NHẬN ĐÃ GIAO HÀNG");
                btnAction.setOnClickListener(v -> openDeliveryConfirm());
                break;

            default: // completed / cancelled
                showSavedPickupPhoto(order);
                btnAction.setVisibility(View.GONE);
                break;
        }

        boolean anyButton = btnAction.getVisibility() == View.VISIBLE || btnNavigate.getVisibility() == View.VISIBLE;
        layoutBottomActions.setVisibility(anyButton ? View.VISIBLE : View.GONE);
        setBusy(busy);
    }

    private void showNavigateButton(String text, Runnable action) {
        btnNavigate.setVisibility(View.VISIBLE);
        btnNavigate.setText(text);
        btnNavigate.setOnClickListener(v -> action.run());
    }

    /** Đơn đã lấy món: hiện lại ảnh món ăn đã chụp tại quán (nếu có) */
    private void showSavedPickupPhoto(Order order) {
        String url = order.getPickupPhotoUrl();
        if (url == null || url.isEmpty()) return;
        cardPickup.setVisibility(View.VISIBLE);
        tvPickupTitle.setText("📸 Ảnh món ăn đã lấy tại quán");
        tvPickupHint.setText("Có thể dùng để đối chiếu với khách khi giao.");
        ivPickupPhoto.setVisibility(View.VISIBLE);
        Glide.with(this).load(Constants.SERVER_URL + url).centerCrop().into(ivPickupPhoto);
    }

    /** VD: "3 phần ăn" (tổng số lượng các món trong đơn) */
    private String describeItems() {
        if (currentItems == null || currentItems.isEmpty()) return "các món";
        int portions = 0;
        for (OrderItem item : currentItems) portions += Math.max(item.getQuantity(), 1);
        return portions + " phần ăn";
    }

    /** Khoá nút trong lúc đang gửi request để tránh bấm 2 lần */
    private void setBusy(boolean isBusy) {
        busy = isBusy;
        btnAction.setEnabled(!isBusy);
        btnNavigate.setEnabled(!isBusy);
        btnTakePickupPhoto.setEnabled(!isBusy);
    }

    // ================== BƯỚC 1: NHẬN ĐƠN ==================

    private void acceptOrder() {
        setBusy(true);
        RetrofitClient.getApiService(this).acceptOrder(orderId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                setBusy(false);
                if (response.isSuccessful()) {
                    Toast.makeText(OrderDetailActivity.this, "Nhận đơn thành công! 🛵", Toast.LENGTH_SHORT).show();
                    pendingMapLeg = MapActivity.LEG_RESTAURANT; // tải lại xong sẽ mở bản đồ đường tới quán
                } else {
                    Toast.makeText(OrderDetailActivity.this,
                            ApiUtils.getErrorMessage(response, "Đơn đã có tài xế khác nhận"), Toast.LENGTH_SHORT).show();
                }
                loadOrderDetail();
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                setBusy(false);
                Toast.makeText(OrderDetailActivity.this, "Lỗi kết nối", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ================== BƯỚC 2: ĐÃ ĐẾN QUÁN ==================

    private void confirmArrived() {
        new AlertDialog.Builder(this)
                .setTitle("Bạn đã đến quán?")
                .setMessage("Xác nhận bạn đã đến " + currentOrder.getRestaurantName()
                        + ".\nSau đó chờ quán làm món, kiểm tra đủ món và chụp ảnh.")
                .setPositiveButton("Đã đến", (d, w) -> sendArrived())
                .setNegativeButton("Chưa", null)
                .show();
    }

    private void sendArrived() {
        setBusy(true);
        RetrofitClient.getApiService(this).arriveAtRestaurant(orderId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                setBusy(false);
                if (response.isSuccessful() && response.body() != null) {
                    Toast.makeText(OrderDetailActivity.this, response.body().getMessage(), Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(OrderDetailActivity.this,
                            ApiUtils.getErrorMessage(response, "Không cập nhật được, thử lại"), Toast.LENGTH_LONG).show();
                }
                loadOrderDetail();
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                setBusy(false);
                Toast.makeText(OrderDetailActivity.this, "Lỗi kết nối", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ================== BƯỚC 3: CHỤP ẢNH + XÁC NHẬN ĐỦ MÓN ==================

    private void launchPickupCamera() {
        ImagePicker.with(this)
                .cameraOnly()              // bắt buộc chụp mới, không chọn ảnh cũ trong thư viện
                .compress(1024)            // tối đa ~1MB
                .maxResultSize(1080, 1080)
                .createIntent(intent -> {
                    pickupPhotoLauncher.launch(intent);
                    return null;
                });
    }

    private void confirmPickup() {
        if (pickupPhotoFile == null || !pickupPhotoFile.exists()) {
            Toast.makeText(this, "Hãy chụp ảnh món ăn trước khi xác nhận", Toast.LENGTH_SHORT).show();
            launchPickupCamera();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Xác nhận đã đủ món?")
                .setMessage("Bạn đã kiểm tra đủ " + describeItems() + " và đã chụp ảnh món ăn.\n\n"
                        + "Sau khi xác nhận, bản đồ sẽ chỉ đường tới chỗ giao hàng.")
                .setPositiveButton("Xác nhận", (d, w) -> sendPickup())
                .setNegativeButton("Kiểm tra lại", null)
                .show();
    }

    private void sendPickup() {
        File photo = pickupPhotoFile;
        if (photo == null) return;
        setBusy(true);

        RequestBody reqFile = RequestBody.create(photo, MediaType.parse("image/jpeg"));
        MultipartBody.Part photoPart = MultipartBody.Part.createFormData("photo", photo.getName(), reqFile);

        RetrofitClient.getApiService(this).confirmPickup(orderId, photoPart).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                setBusy(false);
                if (response.isSuccessful()) {
                    pickupPhotoFile = null;
                    Toast.makeText(OrderDetailActivity.this,
                            "Đã xác nhận đủ món! Đang mở đường tới khách...", Toast.LENGTH_LONG).show();
                    pendingMapLeg = MapActivity.LEG_CUSTOMER; // tải lại xong (Đang giao) sẽ mở bản đồ tới khách
                } else {
                    Toast.makeText(OrderDetailActivity.this,
                            ApiUtils.getErrorMessage(response, "Không xác nhận được, thử lại"), Toast.LENGTH_LONG).show();
                }
                loadOrderDetail();
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                setBusy(false);
                Toast.makeText(OrderDetailActivity.this, "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ================== BẢN ĐỒ TRONG APP ==================

    /** Mở bản đồ Google trong app, vẽ đường tới quán (LEG_RESTAURANT) hoặc tới khách (LEG_CUSTOMER) */
    private void openInAppMap(String leg) {
        if (currentOrder == null) return;
        Intent intent = new Intent(this, MapActivity.class);
        intent.putExtra(MapActivity.EXTRA_ORDER, currentOrder);
        intent.putExtra(MapActivity.EXTRA_LEG, leg);
        intent.putExtra(MapActivity.EXTRA_SHOW_STEP_ACTION, true);
        mapLauncher.launch(intent);
    }

    private void openDeliveryConfirm() {
        if (currentOrder == null) return;
        Intent intent = new Intent(this, DeliveryConfirmActivity.class);
        intent.putExtra("order", currentOrder);
        startActivity(intent);
    }

    // ================== KHÁC ==================

    private void confirmStatusChange(String newStatus, String label) {
        new AlertDialog.Builder(this)
                .setTitle("Xác nhận")
                .setMessage("Chuyển đơn hàng sang trạng thái \"" + label + "\"?")
                .setPositiveButton("Xác nhận", (d, w) -> updateStatus(newStatus))
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void updateStatus(String newStatus) {
        JsonObject body = new JsonObject();
        body.addProperty("status", newStatus);
        RetrofitClient.getApiService(this).updateOrderStatus(orderId, body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(OrderDetailActivity.this, "Cập nhật thành công!", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(OrderDetailActivity.this,
                            ApiUtils.getErrorMessage(response, "Không thể cập nhật trạng thái"), Toast.LENGTH_SHORT).show();
                }
                loadOrderDetail();
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                Toast.makeText(OrderDetailActivity.this, "Lỗi kết nối", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void dialPhone(String phone) {
        if (phone == null || phone.isEmpty()) return;
        startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone)));
    }
}
