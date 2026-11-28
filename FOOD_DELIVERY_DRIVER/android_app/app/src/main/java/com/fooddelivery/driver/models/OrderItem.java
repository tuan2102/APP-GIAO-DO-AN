package com.fooddelivery.driver.models;

import com.google.gson.annotations.SerializedName;

public class OrderItem {
    private int id;
    @SerializedName("item_name")
    private String itemName;
    private int quantity;
    @SerializedName("unit_price")
    private double unitPrice;
    @SerializedName("total_price")
    private double totalPrice;
    private String note;

    public int getId() { return id; }
    public String getItemName() { return itemName != null ? itemName : ""; }
    public int getQuantity() { return quantity; }
    public double getUnitPrice() { return unitPrice; }
    public double getTotalPrice() { return totalPrice; }
    public String getNote() { return note; }
}
