package com.fooddelivery.driver.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.fooddelivery.driver.R;
import com.fooddelivery.driver.models.ApiResponse;
import com.fooddelivery.driver.models.Driver;
import com.fooddelivery.driver.network.RetrofitClient;
import com.fooddelivery.driver.utils.SessionManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterActivity extends AppCompatActivity {
    private TextInputEditText etFullName, etPhone, etEmail, etLicensePlate, etPassword, etConfirmPassword;
    private Spinner spinnerVehicle;
    private MaterialButton btnRegister;
    private ProgressBar progressBar;
    private final String[] vehicleValues = {"motorbike", "bicycle", "car"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        etFullName = findViewById(R.id.etFullName);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        etLicensePlate = findViewById(R.id.etLicensePlate);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        spinnerVehicle = findViewById(R.id.spinnerVehicle);
        btnRegister = findViewById(R.id.btnRegister);
        progressBar = findViewById(R.id.progressBar);

        String[] vehicleLabels = {"🛵 Xe máy", "🚲 Xe đạp", "🚗 Xe ô tô"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, vehicleLabels);
        spinnerVehicle.setAdapter(adapter);

        btnRegister.setOnClickListener(v -> attemptRegister());
    }

    private void attemptRegister() {
        String name = etFullName.getText() != null ? etFullName.getText().toString().trim() : "";
        String phone = etPhone.getText() != null ? etPhone.getText().toString().trim() : "";
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String plate = etLicensePlate.getText() != null ? etLicensePlate.getText().toString().trim() : "";
        String pass = etPassword.getText() != null ? etPassword.getText().toString() : "";
        String confirm = etConfirmPassword.getText() != null ? etConfirmPassword.getText().toString() : "";

        if (name.length() < 2) {
            etFullName.setError("Họ tên tối thiểu 2 ký tự");
            return;
        }
        if (!phone.matches("^(0|\\+84)[0-9]{9}$")) {
            etPhone.setError("Số điện thoại không hợp lệ");
            return;
        }
        if (pass.length() < 6) {
            etPassword.setError("Mật khẩu tối thiểu 6 ký tự");
            return;
        }
        if (!pass.equals(confirm)) {
            etConfirmPassword.setError("Mật khẩu xác nhận không khớp");
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnRegister.setEnabled(false);

        JsonObject body = new JsonObject();
        body.addProperty("full_name", name);
        body.addProperty("phone", phone);
        if (!email.isEmpty()) body.addProperty("email", email);
        body.addProperty("vehicle_type", vehicleValues[spinnerVehicle.getSelectedItemPosition()]);
        if (!plate.isEmpty()) body.addProperty("license_plate", plate);
        body.addProperty("password", pass);

        RetrofitClient.getApiService(this).register(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                progressBar.setVisibility(View.GONE);
                btnRegister.setEnabled(true);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    JsonObject data = response.body().getData();
                    String token = data.get("token").getAsString();
                    Driver driver = new Gson().fromJson(data.get("driver"), Driver.class);
                    new SessionManager(RegisterActivity.this).saveSession(token, driver);

                    Toast.makeText(RegisterActivity.this, "Đăng ký thành công!", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                } else {
                    Toast.makeText(RegisterActivity.this, "Đăng ký thất bại (SĐT có thể đã tồn tại)", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                progressBar.setVisibility(View.GONE);
                btnRegister.setEnabled(true);
                Toast.makeText(RegisterActivity.this, "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
