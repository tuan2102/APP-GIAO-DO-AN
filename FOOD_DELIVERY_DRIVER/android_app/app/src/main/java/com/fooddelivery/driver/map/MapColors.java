package com.fooddelivery.driver.map;

import android.graphics.Color;

/** Màu dùng chung cho cả Google Maps và OpenStreetMap */
final class MapColors {
    static final int ROUTE = Color.parseColor("#1A73E8");          // đường đi: xanh dương
    static final int RESTAURANT = Color.parseColor("#FF6B35");     // ghim quán: cam
    static final int CUSTOMER = Color.parseColor("#E53935");       // ghim khách: đỏ
    static final int CIRCLE_STROKE = Color.parseColor("#FF6B35");
    static final int CIRCLE_FILL = Color.parseColor("#22FF6B35");

    private MapColors() {}
}
