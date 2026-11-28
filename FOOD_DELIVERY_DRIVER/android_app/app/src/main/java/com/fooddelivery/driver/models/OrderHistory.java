package com.fooddelivery.driver.models;

import com.google.gson.annotations.SerializedName;

public class OrderHistory {
    private int id;
    private String status;
    private String note;
    @SerializedName("created_at")
    private String createdAt;

    public int getId() { return id; }
    public String getStatus() { return status; }
    public String getNote() { return note; }
    public String getCreatedAt() { return createdAt; }
}
