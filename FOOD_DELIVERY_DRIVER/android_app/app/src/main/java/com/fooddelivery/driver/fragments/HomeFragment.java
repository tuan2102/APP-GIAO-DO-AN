package com.fooddelivery.driver.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import com.bumptech.glide.Glide;
import com.fooddelivery.driver.R;
import com.fooddelivery.driver.activities.NotificationsActivity;
import com.fooddelivery.driver.activities.OrderDetailActivity;
import com.fooddelivery.driver.adapters.OrderAdapter;
import com.fooddelivery.driver.models.ApiResponse;
import com.fooddelivery.driver.models.Driver;
import com.fooddelivery.driver.models.Order;
import com.fooddelivery.driver.network.RetrofitClient;
import com.fooddelivery.driver.utils.ApiUtils;
import com.fooddelivery.driver.utils.Constants;
import com.fooddelivery.driver.utils.FormatUtils;
import com.fooddelivery.driver.utils.SessionManager;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import de.hdodenhof.circleimageview.CircleImageView;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HomeFragment extends Fragment {
    private SwipeRefreshLayout swipeRefresh;
    private CircleImageView ivAvatar;
    private TextView tvDriverName, tvDriverRating, tvOnlineStatus, tvOrdersToday, tvEarningsToday, tvEmptyHomeOrders;
    private SwitchMaterial switchOnline;
    private RecyclerView rvHomeOrders;
    private OrderAdapter orderAdapter;
    private final List<Order> availableOrders = new ArrayList<>();
    private SessionManager sessionManager;
    private boolean ignoreSwitchChange = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        sessionManager = new SessionManager(requireContext());
        swipeRefresh = view.findViewById(R.id.swipeRefresh);
        ivAvatar = view.findViewById(R.id.ivAvatar);
        tvDriverName = view.findViewById(R.id.tvDriverName);
        tvDriverRating = view.findViewById(R.id.tvDriverRating);
        tvOnlineStatus = view.findViewById(R.id.tvOnlineStatus);
        tvOrdersToday = view.findViewById(R.id.tvOrdersToday);
        tvEarningsToday = view.findViewById(R.id.tvEarningsToday);
        tvEmptyHomeOrders = view.findViewById(R.id.tvEmptyHomeOrders);
        switchOnline = view.findViewById(R.id.switchOnline);
        rvHomeOrders = view.findViewById(R.id.rvHomeOrders);
        ImageButton btnNotif = view.findViewById(R.id.btnNotifications);

        btnNotif.setOnClickListener(v -> startActivity(new Intent(requireContext(), NotificationsActivity.class)));

        rvHomeOrders.setLayoutManager(new LinearLayoutManager(requireContext()));
        orderAdapter = new OrderAdapter(requireContext(), availableOrders, true, new OrderAdapter.OnOrderActionListener() {
            @Override
            public void onOrderClick(Order order) {
                Intent intent = new Intent(requireContext(), OrderDetailActivity.class);
                intent.putExtra("order_id", order.getId());
                startActivity(intent);
            }

            @Override
            public void onAcceptClick(Order order) {
                acceptOrder(order);
            }

            @Override
            public void onRejectClick(Order order) {
                rejectOrder(order);
            }
        });
        rvHomeOrders.setAdapter(orderAdapter);

        switchOnline.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!ignoreSwitchChange) toggleOnlineStatus(isChecked);
        });

        swipeRefresh.setOnRefreshListener(this::loadAllData);
        bindCachedDriver();
        loadAllData();
    }

    private void bindCachedDriver() {
        Driver driver = sessionManager.getDriver();
        if (driver != null) {
            tvDriverName.setText("Xin chào, " + driver.getFullName() + "!");
            tvDriverRating.setText("⭐ " + driver.getRating() + " • " + driver.getTotalDeliveries() + " đơn");
            updateOnlineUI(driver.isOnline());
            if (driver.getAvatarUrl() != null && !driver.getAvatarUrl().isEmpty()) {
                Glide.with(this).load(Constants.SERVER_URL + driver.getAvatarUrl()).into(ivAvatar);
            }
        }
    }

    private void updateOnlineUI(boolean online) {
        ignoreSwitchChange = true;
        switchOnline.setChecked(online);
        ignoreSwitchChange = false;
        tvOnlineStatus.setText(online ? "🟢 Đang hoạt động (Nhận đơn)" : "🔴 Đang ngoại tuyến");
    }

    private void loadAllData() {
        swipeRefresh.setRefreshing(true);
        RetrofitClient.getApiService(requireContext()).getDashboard().enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    Driver driver = new Gson().fromJson(data.get("driver"), Driver.class);
                    if (driver != null) {
                        sessionManager.updateDriver(driver);
                        bindCachedDriver();
                    }
                    JsonObject stats = data.getAsJsonObject("stats");
                    if (stats != null) {
                        tvOrdersToday.setText(String.valueOf(stats.get("total_orders_today").getAsInt()));
                        tvEarningsToday.setText(FormatUtils.formatCurrency(stats.get("total_earnings_today").getAsDouble()));
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {}
        });

        RetrofitClient.getApiService(requireContext()).getAvailableOrders().enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                if (!isAdded()) return;
                swipeRefresh.setRefreshing(false);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Type type = new TypeToken<List<Order>>() {}.getType();
                    List<Order> loaded = new Gson().fromJson(response.body().getData().get("orders"), type);
                    availableOrders.clear();
                    if (loaded != null) availableOrders.addAll(loaded);
                    orderAdapter.notifyDataSetChanged();
                    tvEmptyHomeOrders.setVisibility(availableOrders.isEmpty() ? View.VISIBLE : View.GONE);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                swipeRefresh.setRefreshing(false);
            }
        });
    }

    private void toggleOnlineStatus(boolean isOnline) {
        JsonObject body = new JsonObject();
        body.addProperty("is_online", isOnline);
        RetrofitClient.getApiService(requireContext()).toggleOnlineStatus(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                if (!isAdded()) return;
                if (response.isSuccessful()) {
                    updateOnlineUI(isOnline);
                    Toast.makeText(requireContext(), isOnline ? "Đã bật nhận đơn" : "Đã tắt nhận đơn", Toast.LENGTH_SHORT).show();
                } else {
                    updateOnlineUI(!isOnline);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                if (isAdded()) updateOnlineUI(!isOnline);
            }
        });
    }

    private void acceptOrder(Order order) {
        RetrofitClient.getApiService(requireContext()).acceptOrder(order.getId()).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                if (!isAdded()) return;
                if (response.isSuccessful()) {
                    Toast.makeText(requireContext(), "Đã nhận đơn #" + order.getOrderCode(), Toast.LENGTH_SHORT).show();
                    openOrderAndNavigate(order);
                } else {
                    Toast.makeText(requireContext(),
                            ApiUtils.getErrorMessage(response, "Đơn đã có tài xế khác nhận"), Toast.LENGTH_SHORT).show();
                }
                loadAllData();
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                if (isAdded()) Toast.makeText(requireContext(), "Lỗi kết nối", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** Sau khi nhận đơn: mở chi tiết đơn, màn hình đó tự bật Google Maps chỉ đường tới quán */
    private void openOrderAndNavigate(Order order) {
        Intent intent = new Intent(requireContext(), OrderDetailActivity.class);
        intent.putExtra("order_id", order.getId());
        intent.putExtra(OrderDetailActivity.EXTRA_AUTO_NAVIGATE, true);
        startActivity(intent);
    }

    private void rejectOrder(Order order) {
        JsonObject body = new JsonObject();
        body.addProperty("reason", "Tài xế từ chối");
        RetrofitClient.getApiService(requireContext()).rejectOrder(order.getId(), body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                if (!isAdded()) return;
                availableOrders.remove(order);
                orderAdapter.notifyDataSetChanged();
                tvEmptyHomeOrders.setVisibility(availableOrders.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {}
        });
    }
}
