package com.fooddelivery.driver.activities;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.fooddelivery.driver.R;
import com.fooddelivery.driver.models.ApiResponse;
import com.fooddelivery.driver.models.Order;
import com.fooddelivery.driver.network.RetrofitClient;
import com.fooddelivery.driver.utils.FormatUtils;
import com.github.dhaval2404.imagepicker.ImagePicker;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.JsonObject;
import java.io.File;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DeliveryConfirmActivity extends AppCompatActivity {
    private Order order;
    private ImageView ivPhotoPreview;
    private TextInputEditText etOtp, etNote;
    private ProgressBar progressBar;
    private MaterialButton btnConfirm;
    private File selectedFile;

    private final ActivityResultLauncher<Intent> imagePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (uri != null) {
                        ivPhotoPreview.setImageURI(uri);
                        if (uri.getPath() != null) {
                            selectedFile = new File(uri.getPath());
                        }
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_delivery_confirm);

        order = (Order) getIntent().getSerializableExtra("order");

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        TextView tvCustomerInfo = findViewById(R.id.tvCustomerInfo);
        TextView tvAddress = findViewById(R.id.tvAddress);
        TextView tvFee = findViewById(R.id.tvFee);
        ivPhotoPreview = findViewById(R.id.ivPhotoPreview);
        etOtp = findViewById(R.id.etOtp);
        etNote = findViewById(R.id.etNote);
        progressBar = findViewById(R.id.progressBar);
        btnConfirm = findViewById(R.id.btnConfirm);
        MaterialButton btnTakePhoto = findViewById(R.id.btnTakePhoto);

        if (order != null) {
            tvCustomerInfo.setText(order.getCustomerName() + " • " + order.getCustomerPhone());
            tvAddress.setText("📍 " + order.getDeliveryAddress());
            tvFee.setText("💰 Phí giao: " + FormatUtils.formatCurrency(order.getDeliveryFee()));
        }

        btnTakePhoto.setOnClickListener(v -> {
            ImagePicker.with(this)
                    .compress(1024)
                    .maxResultSize(1080, 1080)
                    .createIntent(intent -> {
                        imagePickerLauncher.launch(intent);
                        return null;
                    });
        });

        btnConfirm.setOnClickListener(v -> submitConfirmation());
    }

    private void submitConfirmation() {
        if (order == null) return;
        progressBar.setVisibility(View.VISIBLE);
        btnConfirm.setEnabled(false);

        MultipartBody.Part photoPart = null;
        if (selectedFile != null && selectedFile.exists()) {
            RequestBody reqFile = RequestBody.create(selectedFile, MediaType.parse("image/jpeg"));
            photoPart = MultipartBody.Part.createFormData("photo", selectedFile.getName(), reqFile);
        }

        String otp = etOtp.getText() != null ? etOtp.getText().toString().trim() : "";
        String note = etNote.getText() != null ? etNote.getText().toString().trim() : "";

        RequestBody otpBody = otp.isEmpty() ? null : RequestBody.create(otp, MediaType.parse("text/plain"));
        RequestBody noteBody = RequestBody.create(note.isEmpty() ? "Giao hàng thành công" : note, MediaType.parse("text/plain"));

        RetrofitClient.getApiService(this).confirmDelivery(order.getId(), photoPart, otpBody, noteBody)
                .enqueue(new Callback<ApiResponse<JsonObject>>() {
                    @Override
                    public void onResponse(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Response<ApiResponse<JsonObject>> response) {
                        progressBar.setVisibility(View.GONE);
                        btnConfirm.setEnabled(true);
                        if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            Toast.makeText(DeliveryConfirmActivity.this, "Xác nhận giao hàng thành công! 🎉", Toast.LENGTH_LONG).show();
                            finish();
                        } else {
                            Toast.makeText(DeliveryConfirmActivity.this, "Xác nhận thất bại, kiểm tra lại OTP", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<JsonObject>> call, @NonNull Throwable t) {
                        progressBar.setVisibility(View.GONE);
                        btnConfirm.setEnabled(true);
                        Toast.makeText(DeliveryConfirmActivity.this, "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
