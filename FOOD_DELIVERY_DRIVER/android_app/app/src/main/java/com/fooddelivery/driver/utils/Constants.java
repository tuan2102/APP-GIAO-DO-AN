package com.fooddelivery.driver.utils;

public class Constants {
    // Dùng 10.0.2.2 cho Android Emulator, hoặc IP LAN máy tính khi chạy máy thật
    public static final String BASE_URL = "http://10.0.2.2:3000/api/";
    public static final String SERVER_URL = "http://10.0.2.2:3000";

    public static final String PREF_NAME = "FoodDeliveryDriverPrefs";
    public static final String KEY_TOKEN = "auth_token";
    public static final String KEY_DRIVER_JSON = "driver_json";

    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_ACCEPTED = "accepted";
    public static final String STATUS_PICKED_UP = "picked_up";
    public static final String STATUS_DELIVERING = "delivering";
    public static final String STATUS_COMPLETED = "completed";
    public static final String STATUS_CANCELLED = "cancelled";
    /** Chỉ để hiển thị (cột status vẫn là "accepted"): tài xế đã đến quán, đang chờ lấy món */
    public static final String STATUS_ARRIVED = "arrived";
}
