package com.fooddelivery.driver.utils;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

/**
 * Mở Google Maps chỉ đường tới một điểm (quán hoặc khách).
 * Không cần API key: dùng app Google Maps có sẵn trên điện thoại,
 * nếu máy không có app thì mở Google Maps trên trình duyệt.
 */
public final class NavigationUtils {
    private static final String GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps";

    private NavigationUtils() {}

    /**
     * @param lat, lng     toạ độ điểm đến (có thể null, khi đó dùng địa chỉ)
     * @param address      địa chỉ dạng chữ, dùng khi không có toạ độ
     * @param vehicleType  motorbike / bicycle / car (theo hồ sơ tài xế)
     * @return true nếu đã mở được bản đồ
     */
    public static boolean openDirections(Context context, Double lat, Double lng,
                                         String address, String vehicleType) {
        String destination = buildDestination(lat, lng, address);
        if (destination == null) {
            Toast.makeText(context, "Đơn hàng không có toạ độ/địa chỉ để chỉ đường", Toast.LENGTH_SHORT).show();
            return false;
        }

        // 1) App Google Maps: vào thẳng chế độ dẫn đường từng chặng
        Intent navIntent = new Intent(Intent.ACTION_VIEW,
                Uri.parse("google.navigation:q=" + destination + "&mode=" + appTravelMode(vehicleType)));
        navIntent.setPackage(GOOGLE_MAPS_PACKAGE);
        try {
            context.startActivity(navIntent);
            return true;
        } catch (ActivityNotFoundException ignored) {
            // Máy không có app Google Maps -> thử trình duyệt
        }

        // 2) Google Maps trên trình duyệt (hoặc app bản đồ khác nhận link này)
        Uri webUri = Uri.parse("https://www.google.com/maps/dir/?api=1"
                + "&destination=" + destination
                + "&travelmode=" + webTravelMode(vehicleType)
                + "&dir_action=navigate");
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, webUri));
            return true;
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, "Máy chưa cài Google Maps hoặc trình duyệt", Toast.LENGTH_LONG).show();
            return false;
        }
    }

    /** "lat,lng" nếu có toạ độ hợp lệ, nếu không thì dùng địa chỉ (đã mã hoá cho URL) */
    private static String buildDestination(Double lat, Double lng, String address) {
        if (lat != null && lng != null && !(lat == 0 && lng == 0)) {
            return lat + "," + lng;
        }
        if (address != null && !address.trim().isEmpty()) {
            return Uri.encode(address.trim());
        }
        return null;
    }

    /** Chế độ của app Google Maps: l = xe máy (2 bánh), b = xe đạp, d = ô tô */
    private static String appTravelMode(String vehicleType) {
        if ("car".equals(vehicleType)) return "d";
        if ("bicycle".equals(vehicleType)) return "b";
        return "l";
    }

    /** Chế độ của Google Maps trên web */
    private static String webTravelMode(String vehicleType) {
        if ("car".equals(vehicleType)) return "driving";
        if ("bicycle".equals(vehicleType)) return "bicycling";
        return "two-wheeler";
    }
}
