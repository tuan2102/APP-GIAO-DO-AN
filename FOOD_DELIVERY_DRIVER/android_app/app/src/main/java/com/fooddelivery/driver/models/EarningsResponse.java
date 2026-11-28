package com.fooddelivery.driver.models;

import com.google.gson.annotations.SerializedName;

public class EarningsResponse {
    public static class PeriodStat {
        private int orders;
        private double total;

        public int getOrders() { return orders; }
        public double getTotal() { return total; }
    }

    public static class SummaryData {
        private PeriodStat today;
        @SerializedName("this_week")
        private PeriodStat thisWeek;
        @SerializedName("this_month")
        private PeriodStat thisMonth;
        @SerializedName("all_time")
        private PeriodStat allTime;

        public PeriodStat getToday() { return today; }
        public PeriodStat getThisWeek() { return thisWeek; }
        public PeriodStat getThisMonth() { return thisMonth; }
        public PeriodStat getAllTime() { return allTime; }
    }

    public static class DailyChartItem {
        private String date;
        private int orders;
        private double total;

        public String getDate() { return date; }
        public int getOrders() { return orders; }
        public double getTotal() { return total; }
    }

    public static class EarningHistoryItem {
        private int id;
        private double amount;
        private String type;
        @SerializedName("earned_at")
        private String earnedAt;
        @SerializedName("order_code")
        private String orderCode;
        @SerializedName("delivery_address")
        private String deliveryAddress;

        public int getId() { return id; }
        public double getAmount() { return amount; }
        public String getType() { return type; }
        public String getEarnedAt() { return earnedAt; }
        public String getOrderCode() { return orderCode; }
        public String getDeliveryAddress() { return deliveryAddress; }
    }
}
