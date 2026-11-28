package com.fooddelivery.driver.utils;

import android.content.Context;
import androidx.core.content.ContextCompat;
import com.fooddelivery.driver.R;
import com.fooddelivery.driver.models.Order;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class FormatUtils {
    public static String formatCurrency(double amount) {
        NumberFormat formatter = NumberFormat.getInstance(new Locale("vi", "VN"));
        return formatter.format(Math.round(amount)) + "đ";
    }

    /** 0.85 -> "850 m", 2.34 -> "2,3 km" */
    public static String formatDistanceKm(double km) {
        if (km < 1) return Math.round(km * 1000) + " m";
        NumberFormat nf = NumberFormat.getNumberInstance(new Locale("vi", "VN"));
        nf.setMaximumFractionDigits(1);
        return nf.format(km) + " km";
    }

    public static String formatDateTime(String isoString) {
        if (isoString == null || isoString.isEmpty()) return "-";
        try {
            String clean = isoString.replace("Z", "");
            SimpleDateFormat inFormat;
            if (clean.contains(".")) {
                inFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS", Locale.getDefault());
            } else if (clean.contains("T")) {
                inFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
            } else {
                inFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            }
            inFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date date = inFormat.parse(clean);
            SimpleDateFormat outFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
            return date != null ? outFormat.format(date) : isoString;
        } catch (Exception e) {
            return isoString;
        }
    }

    public static String getStatusVietnamese(String status) {
        if (status == null) return "";
        switch (status) {
            case Constants.STATUS_PENDING: return "Chờ nhận";
            case Constants.STATUS_ACCEPTED: return "Đã nhận";
            case Constants.STATUS_ARRIVED: return "Đã đến quán";
            case Constants.STATUS_PICKED_UP: return "Đã lấy hàng";
            case Constants.STATUS_DELIVERING: return "Đang giao";
            case Constants.STATUS_COMPLETED: return "Hoàn thành";
            case Constants.STATUS_CANCELLED: return "Đã hủy";
            default: return status;
        }
    }

    public static int getStatusColor(Context context, String status) {
        if (status == null) return ContextCompat.getColor(context, R.color.gray);
        switch (status) {
            case Constants.STATUS_PENDING: return ContextCompat.getColor(context, R.color.warning);
            case Constants.STATUS_ACCEPTED: return ContextCompat.getColor(context, R.color.info);
            case Constants.STATUS_ARRIVED: return ContextCompat.getColor(context, R.color.secondary_light);
            case Constants.STATUS_PICKED_UP: return ContextCompat.getColor(context, R.color.secondary);
            case Constants.STATUS_DELIVERING: return ContextCompat.getColor(context, R.color.primary);
            case Constants.STATUS_COMPLETED: return ContextCompat.getColor(context, R.color.success);
            case Constants.STATUS_CANCELLED: return ContextCompat.getColor(context, R.color.error);
            default: return ContextCompat.getColor(context, R.color.gray);
        }
    }

    /** Trạng thái để hiển thị: đơn "accepted" mà tài xế đã đến quán thì hiện "Đã đến quán" */
    public static String getDisplayStatus(Order order) {
        if (order == null) return "";
        if (Constants.STATUS_ACCEPTED.equals(order.getStatus()) && order.hasArrivedAtRestaurant()) {
            return Constants.STATUS_ARRIVED;
        }
        return order.getStatus();
    }

    public static String getVehicleVietnamese(String type) {
        if ("bicycle".equals(type)) return "Xe đạp";
        if ("car".equals(type)) return "Ô tô";
        return "Xe máy";
    }
}
