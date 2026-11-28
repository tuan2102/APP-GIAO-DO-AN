package com.fooddelivery.driver.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import com.fooddelivery.driver.R;
import com.fooddelivery.driver.activities.OrderDetailActivity;
import com.fooddelivery.driver.adapters.OrderAdapter;
import com.fooddelivery.driver.models.ApiResponse;
import com.fooddelivery.driver.models.Order;
import com.fooddelivery.driver.network.RetrofitClient;
import com.fooddelivery.driver.utils.ApiUtils;
import com.google.android.material.tabs.TabLayout;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class OrdersFragment extends Fragment {
    private TabLayout tabLayout;
    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView rvOrders;
    private TextView tvEmpty;
    private final List<Order> orderList = new ArrayList<>();
    private OrderAdapter adapter;
    private int currentTab = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_orders, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        tabLayout = view.findViewById(R.id.tabLayout);
        swipeRefresh = view.findViewById(R.id.swipeRefresh);
        rvOrders = view.findViewById(R.id.rvOrders);
        tvEmpty = view.findViewById(R.id.tvEmpty);

        rvOrders.setLayoutManager(new LinearLayoutManager(requireContext()));
        setupAdapter(true);

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentTab = tab.getPosition();
                setupAdapter(currentTab == 0);
                loadOrders();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) { loadOrders(); }
        });

        swipeRefresh.setOnRefreshListener(this::loadOrders);
        loadOrders();
    }

    private void setupAdapter(boolean showActions) {
        adapter = new OrderAdapter(requireContext(), orderList, showActions, new OrderAdapter.OnOrderActionListener() {
            @Override
            public void onOrderClick(Order order) {
                Intent intent = new Intent(requireContext(), OrderDetailActivity.class);
                intent.putExtra("order_id", order.getId());
                startActivity(intent);
            }

            @Override
            public void onAcceptClick(Order order) {
                RetrofitClient.getApiService(requireContext()).acceptOrder(order.getId()).enqueue(new Callback<ApiResponse<JsonObject>>() {
                    @Override
                    public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                        if (!isAdded()) return;
                        if (response.isSuccessful()) {
                            Toast.makeText(requireContext(), "Nhận đơn thành công!", Toast.LENGTH_SHORT).show();
                            // Mở chi tiết đơn, màn hình đó tự bật Google Maps chỉ đường tới quán
                            Intent intent = new Intent(requireContext(), OrderDetailActivity.class);
                            intent.putExtra("order_id", order.getId());
                            intent.putExtra(OrderDetailActivity.EXTRA_AUTO_NAVIGATE, true);
                            startActivity(intent);
                        } else {
                            Toast.makeText(requireContext(),
                                    ApiUtils.getErrorMessage(response, "Đơn đã có tài xế khác nhận"), Toast.LENGTH_SHORT).show();
                        }
                        loadOrders();
                    }
                    @Override public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                        if (isAdded()) Toast.makeText(requireContext(), "Lỗi kết nối", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onRejectClick(Order order) {
                JsonObject body = new JsonObject();
                body.addProperty("reason", "Tài xế từ chối");
                RetrofitClient.getApiService(requireContext()).rejectOrder(order.getId(), body).enqueue(new Callback<ApiResponse<JsonObject>>() {
                    @Override
                    public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                        if (isAdded()) loadOrders();
                    }
                    @Override public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {}
                });
            }
        });
        rvOrders.setAdapter(adapter);
    }

    private void loadOrders() {
        swipeRefresh.setRefreshing(true);
        Call<ApiResponse<JsonObject>> call;
        if (currentTab == 0) call = RetrofitClient.getApiService(requireContext()).getAvailableOrders();
        else if (currentTab == 1) call = RetrofitClient.getApiService(requireContext()).getMyActiveOrders();
        else call = RetrofitClient.getApiService(requireContext()).getOrderHistory(1, 30);

        call.enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                if (!isAdded()) return;
                swipeRefresh.setRefreshing(false);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Type type = new TypeToken<List<Order>>() {}.getType();
                    List<Order> loaded = new Gson().fromJson(response.body().getData().get("orders"), type);
                    orderList.clear();
                    if (loaded != null) orderList.addAll(loaded);
                    adapter.notifyDataSetChanged();
                    tvEmpty.setVisibility(orderList.isEmpty() ? View.VISIBLE : View.GONE);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                swipeRefresh.setRefreshing(false);
                Toast.makeText(requireContext(), "Lỗi tải danh sách đơn", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
