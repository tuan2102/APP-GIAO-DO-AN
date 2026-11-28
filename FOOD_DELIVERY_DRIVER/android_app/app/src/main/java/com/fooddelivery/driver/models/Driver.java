package com.fooddelivery.driver.models;

import com.google.gson.annotations.SerializedName;

public class Driver {
    private int id;
    @SerializedName("full_name")
    private String fullName;
    private String phone;
    private String email;
    @SerializedName("avatar_url")
    private String avatarUrl;
    @SerializedName("vehicle_type")
    private String vehicleType;
    @SerializedName("license_plate")
    private String licensePlate;
    private String status;
    @SerializedName("is_online")
    private int isOnline;
    private double rating;
    @SerializedName("total_deliveries")
    private int totalDeliveries;
    @SerializedName("created_at")
    private String createdAt;

    public int getId() { return id; }
    public String getFullName() { return fullName != null ? fullName : "Tài xế"; }
    public String getPhone() { return phone != null ? phone : ""; }
    public String getEmail() { return email; }
    public String getAvatarUrl() { return avatarUrl; }
    public String getVehicleType() { return vehicleType != null ? vehicleType : "motorbike"; }
    public String getLicensePlate() { return licensePlate; }
    public String getStatus() { return status != null ? status : "active"; }
    public boolean isOnline() { return isOnline == 1; }
    public void setIsOnline(int online) { this.isOnline = online; }
    public double getRating() { return rating > 0 ? rating : 5.0; }
    public int getTotalDeliveries() { return totalDeliveries; }
    public String getCreatedAt() { return createdAt; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public void setEmail(String email) { this.email = email; }
    public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }
    public void setLicensePlate(String licensePlate) { this.licensePlate = licensePlate; }
}
