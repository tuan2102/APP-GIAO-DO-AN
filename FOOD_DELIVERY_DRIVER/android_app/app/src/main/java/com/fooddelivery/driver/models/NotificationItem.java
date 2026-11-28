package com.fooddelivery.driver.models;

import com.google.gson.annotations.SerializedName;

public class NotificationItem {
    private int id;
    private String title;
    private String message;
    private String type;
    @SerializedName("order_id")
    private Integer orderId;
    @SerializedName("is_read")
    private int isRead;
    @SerializedName("created_at")
    private String createdAt;

    public int getId() { return id; }
    public String getTitle() { return title != null ? title : ""; }
    public String getMessage() { return message != null ? message : ""; }
    public String getType() { return type; }
    public Integer getOrderId() { return orderId; }
    public boolean isRead() { return isRead == 1; }
    public void setIsRead(int read) { this.isRead = read; }
    public String getCreatedAt() { return createdAt; }
}
