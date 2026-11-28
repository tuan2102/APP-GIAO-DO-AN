package com.fooddelivery.driver.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.fooddelivery.driver.R;
import com.fooddelivery.driver.models.ApiResponse;
import com.fooddelivery.driver.network.RetrofitClient;
import com.fooddelivery.driver.utils.SessionManager;
import com.google.gson.JsonObject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Màn hình chờ khi mở app:
 *  - Chưa đăng nhập                -> màn hình Đăng nhập
 *  - Đã đăng nhập, phiên còn hạn   -> màn hình chính (bản đồ quét đơn)
 *  - Phiên hết hạn / không hợp lệ  -> đăng xuất, bắt đăng nhập lại
 */
public class SplashActivity extends AppCompatActivity {
    private static final long MIN_SPLASH_MS = 1200;
    private static final long MAX_WAIT_MS = 4000; // server chậm/không chạy thì vẫn vào app

    private final Handler handler = new Handler(Looper.getMainLooper());
    private long startedAt;
    private boolean navigated;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        startedAt = SystemClock.elapsedRealtime();

        SessionManager session = new SessionManager(this);
        if (!session.isLoggedIn()) {
            goTo(LoginActivity.class);
            return;
        }

        // Kiểm tra token còn hợp lệ không
        RetrofitClient.getApiService(this).getMe().enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                if (navigated) return; // đã vào app vì server trả lời quá chậm
                if (response.code() == 401 || response.code() == 403 || response.code() == 404) {
                    session.logout();
                    Toast.makeText(SplashActivity.this, "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại",
                            Toast.LENGTH_LONG).show();
                    goTo(LoginActivity.class);
                } else {
                    goTo(MainActivity.class);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                goTo(MainActivity.class); // mất mạng: vẫn vào app, các màn hình sẽ tự báo lỗi kết nối
            }
        });
        handler.postDelayed(() -> goTo(MainActivity.class), MAX_WAIT_MS);
    }

    /** Chuyển màn hình (chỉ một lần), giữ logo tối thiểu MIN_SPLASH_MS */
    private void goTo(Class<?> target) {
        long remaining = Math.max(0, MIN_SPLASH_MS - (SystemClock.elapsedRealtime() - startedAt));
        handler.postDelayed(() -> {
            if (navigated || isFinishing()) return;
            navigated = true;
            startActivity(new Intent(this, target));
            finish();
        }, remaining);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
