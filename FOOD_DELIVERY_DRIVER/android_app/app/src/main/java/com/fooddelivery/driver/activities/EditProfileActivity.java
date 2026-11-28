package com.fooddelivery.driver.activities;

import android.os.Bundle;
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

public class EditProfileActivity extends AppCompatActivity {
    private TextInputEditText etFullName, etEmail, etLicensePlate;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        sessionManager = new SessionManager(this);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etLicensePlate = findViewById(R.id.etLicensePlate);
        MaterialButton btnSave = findViewById(R.id.btnSave);

        Driver driver = sessionManager.getDriver();
        if (driver != null) {
            etFullName.setText(driver.getFullName());
            etEmail.setText(driver.getEmail());
            etLicensePlate.setText(driver.getLicensePlate());
        }

        btnSave.setOnClickListener(v -> saveProfile());
    }

    private void saveProfile() {
        String name = etFullName.getText() != null ? etFullName.getText().toString().trim() : "";
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String plate = etLicensePlate.getText() != null ? etLicensePlate.getText().toString().trim() : "";

        if (name.length() < 2) {
            etFullName.setError("Họ tên tối thiểu 2 ký tự");
            return;
        }

        JsonObject body = new JsonObject();
        body.addProperty("full_name", name);
        if (!email.isEmpty()) body.addProperty("email", email);
        if (!plate.isEmpty()) body.addProperty("license_plate", plate);

        RetrofitClient.getApiService(this).updateProfile(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Driver updated = new Gson().fromJson(response.body().getData().get("driver"), Driver.class);
                    sessionManager.updateDriver(updated);
                    Toast.makeText(EditProfileActivity.this, "Cập nhật hồ sơ thành công!", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(EditProfileActivity.this, "Cập nhật thất bại", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                Toast.makeText(EditProfileActivity.this, "Lỗi kết nối", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
