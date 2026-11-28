package com.fooddelivery.driver.activities;

import android.os.Bundle;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import com.fooddelivery.driver.R;
import com.fooddelivery.driver.adapters.NotificationAdapter;
import com.fooddelivery.driver.models.ApiResponse;
import com.fooddelivery.driver.models.NotificationItem;
import com.fooddelivery.driver.network.RetrofitClient;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NotificationsActivity extends AppCompatActivity {
    private SwipeRefreshLayout swipeRefresh;
    private final List<NotificationItem> list = new ArrayList<>();
    private NotificationAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        swipeRefresh = findViewById(R.id.swipeRefresh);
        RecyclerView rv = findViewById(R.id.rvNotifications);
        rv.setLayoutManager(new LinearLayoutManager(this));

        adapter = new NotificationAdapter(list, (item, position) -> {
            if (!item.isRead()) {
                item.setIsRead(1);
                adapter.notifyItemChanged(position);
                RetrofitClient.getApiService(this).markNotificationRead(item.getId()).enqueue(new Callback<ApiResponse<JsonObject>>() {
                    @Override public void onResponse(@NonNull Call<ApiResponse<JsonObject>> c, @NonNull Response<ApiResponse<JsonObject>> r) {}
                    @Override public void onFailure(@NonNull Call<ApiResponse<JsonObject>> c, @NonNull Throwable t) {}
                });
            }
        });
        rv.setAdapter(adapter);

        swipeRefresh.setOnRefreshListener(this::loadNotifications);
        loadNotifications();
    }

    private void loadNotifications() {
        swipeRefresh.setRefreshing(true);
        RetrofitClient.getApiService(this).getNotifications().enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                swipeRefresh.setRefreshing(false);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Type type = new TypeToken<List<NotificationItem>>() {}.getType();
                    List<NotificationItem> loaded = new Gson().fromJson(response.body().getData().get("notifications"), type);
                    list.clear();
                    if (loaded != null) list.addAll(loaded);
                    adapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                swipeRefresh.setRefreshing(false);
                Toast.makeText(NotificationsActivity.this, "Lỗi tải thông báo", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
