package com.fooddelivery.driver.models;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;

public class Order implements Serializable {
    private int id;
    @SerializedName("order_code")
    private String orderCode;
    private String status;
    @SerializedName("customer_name")
    private String customerName;
    @SerializedName("customer_phone")
    private String customerPhone;
    @SerializedName("pickup_address")
    private String pickupAddress;
    @SerializedName("delivery_address")
    private String deliveryAddress;
    @SerializedName("pickup_lat")
    private Double pickupLat;
    @SerializedName("pickup_lng")
    private Double pickupLng;
    @SerializedName("delivery_lat")
    private Double deliveryLat;
    @SerializedName("delivery_lng")
    private Double deliveryLng;
    private double subtotal;
    @SerializedName("delivery_fee")
    private double deliveryFee;
    @SerializedName("total_amount")
    private double totalAmount;
    private String note;
    @SerializedName("restaurant_name")
    private String restaurantName;
    @SerializedName("restaurant_phone")
    private String restaurantPhone;
    @SerializedName("restaurant_address")
    private String restaurantAddress;
    @SerializedName("restaurant_lat")
    private Double restaurantLat;
    @SerializedName("restaurant_lng")
    private Double restaurantLng;
    @SerializedName("created_at")
    private String createdAt;
    @SerializedName("arrived_at")
    private String arrivedAt;
    @SerializedName("pickup_photo_url")
    private String pickupPhotoUrl;
    /** Khoảng cách tài xế -> quán (km), chỉ có khi quét đơn gần bạn */
    @SerializedName("distance_km")
    private Double distanceKm;
    /** Quãng đường quán -> khách (km, đường chim bay) */
    @SerializedName("delivery_distance_km")
    private Double deliveryDistanceKm;

    public int getId() { return id; }
    public String getOrderCode() { return orderCode != null ? orderCode : ""; }
    public String getStatus() { return status != null ? status : "pending"; }
    public String getCustomerName() { return customerName != null ? customerName : ""; }
    public String getCustomerPhone() { return customerPhone != null ? customerPhone : ""; }
    public String getPickupAddress() { return pickupAddress != null ? pickupAddress : ""; }
    public String getDeliveryAddress() { return deliveryAddress != null ? deliveryAddress : ""; }
    public Double getPickupLat() { return pickupLat; }
    public Double getPickupLng() { return pickupLng; }
    public Double getDeliveryLat() { return deliveryLat; }
    public Double getDeliveryLng() { return deliveryLng; }
    public double getSubtotal() { return subtotal; }
    public double getDeliveryFee() { return deliveryFee; }
    public double getTotalAmount() { return totalAmount; }
    public String getNote() { return note; }
    public String getRestaurantName() { return restaurantName != null ? restaurantName : "Nhà hàng"; }
    public String getRestaurantPhone() { return restaurantPhone != null ? restaurantPhone : ""; }
    public String getRestaurantAddress() { return restaurantAddress != null ? restaurantAddress : ""; }
    public Double getRestaurantLat() { return restaurantLat != null ? restaurantLat : pickupLat; }
    public Double getRestaurantLng() { return restaurantLng != null ? restaurantLng : pickupLng; }
    public String getCreatedAt() { return createdAt; }
    public String getArrivedAt() { return arrivedAt; }
    public String getPickupPhotoUrl() { return pickupPhotoUrl; }
    public Double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(Double distanceKm) { this.distanceKm = distanceKm; }
    public Double getDeliveryDistanceKm() { return deliveryDistanceKm; }

    /** Tài xế đã bấm "Đã đến quán" chưa */
    public boolean hasArrivedAtRestaurant() { return arrivedAt != null && !arrivedAt.isEmpty(); }

    /** Toạ độ điểm lấy hàng: ưu tiên toạ độ ghi trên đơn, không có thì lấy toạ độ nhà hàng */
    public Double getPickupPointLat() { return pickupLat != null ? pickupLat : restaurantLat; }
    public Double getPickupPointLng() { return pickupLng != null ? pickupLng : restaurantLng; }
}
