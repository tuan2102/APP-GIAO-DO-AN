package com.fooddelivery.driver.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import com.bumptech.glide.Glide;
import com.fooddelivery.driver.R;
import com.fooddelivery.driver.activities.EditProfileActivity;
import com.fooddelivery.driver.activities.LoginActivity;
import com.fooddelivery.driver.models.Driver;
import com.fooddelivery.driver.utils.Constants;
import com.fooddelivery.driver.utils.FormatUtils;
import com.fooddelivery.driver.utils.SessionManager;
import com.google.android.material.button.MaterialButton;
import de.hdodenhof.circleimageview.CircleImageView;

public class ProfileFragment extends Fragment {
    private CircleImageView ivProfileAvatar;
    private TextView tvProfileName, tvProfilePhone, tvEmail, tvVehicle, tvLicensePlate, tvTotalDeliveries;
    private SessionManager sessionManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        sessionManager = new SessionManager(requireContext());
        ivProfileAvatar = view.findViewById(R.id.ivProfileAvatar);
        tvProfileName = view.findViewById(R.id.tvProfileName);
        tvProfilePhone = view.findViewById(R.id.tvProfilePhone);
        tvEmail = view.findViewById(R.id.tvEmail);
        tvVehicle = view.findViewById(R.id.tvVehicle);
        tvLicensePlate = view.findViewById(R.id.tvLicensePlate);
        tvTotalDeliveries = view.findViewById(R.id.tvTotalDeliveries);
        MaterialButton btnEditProfile = view.findViewById(R.id.btnEditProfile);
        MaterialButton btnLogout = view.findViewById(R.id.btnLogout);

        btnEditProfile.setOnClickListener(v -> startActivity(new Intent(requireContext(), EditProfileActivity.class)));

        btnLogout.setOnClickListener(v -> new AlertDialog.Builder(requireContext())
                .setTitle("Đăng xuất")
                .setMessage("Bạn có chắc muốn đăng xuất khỏi ứng dụng?")
                .setPositiveButton("Đăng xuất", (d, w) -> {
                    sessionManager.logout();
                    Intent intent = new Intent(requireContext(), LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .setNegativeButton("Hủy", null)
                .show());

        bindProfile();
    }

    @Override
    public void onResume() {
        super.onResume();
        bindProfile();
    }

    private void bindProfile() {
        Driver driver = sessionManager.getDriver();
        if (driver == null) return;
        tvProfileName.setText(driver.getFullName());
        tvProfilePhone.setText(driver.getPhone());
        tvEmail.setText("Email: " + (driver.getEmail() != null ? driver.getEmail() : "Chưa cập nhật"));
        tvVehicle.setText("Phương tiện: " + FormatUtils.getVehicleVietnamese(driver.getVehicleType()));
        tvLicensePlate.setText("Biển số: " + (driver.getLicensePlate() != null ? driver.getLicensePlate() : "Chưa cập nhật"));
        tvTotalDeliveries.setText("Tổng đơn đã giao: " + driver.getTotalDeliveries());

        if (driver.getAvatarUrl() != null && !driver.getAvatarUrl().isEmpty()) {
            Glide.with(this).load(Constants.SERVER_URL + driver.getAvatarUrl()).into(ivProfileAvatar);
        }
    }
}
