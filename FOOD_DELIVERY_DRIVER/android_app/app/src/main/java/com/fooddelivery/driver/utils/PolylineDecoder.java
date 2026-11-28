package com.fooddelivery.driver.utils;

import com.google.android.gms.maps.model.LatLng;
import java.util.ArrayList;
import java.util.List;

/** Giải mã "encoded polyline" (định dạng đường đi của Google) thành danh sách toạ độ */
public final class PolylineDecoder {
    private PolylineDecoder() {}

    public static List<LatLng> decode(String encoded) {
        List<LatLng> points = new ArrayList<>();
        if (encoded == null) return points;

        int index = 0;
        int lat = 0;
        int lng = 0;
        int length = encoded.length();

        while (index < length) {
            int result = 0;
            int shift = 0;
            int b;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20 && index < length);
            lat += (result & 1) != 0 ? ~(result >> 1) : (result >> 1);

            result = 0;
            shift = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20 && index < length);
            lng += (result & 1) != 0 ? ~(result >> 1) : (result >> 1);

            points.add(new LatLng(lat / 1E5, lng / 1E5));
        }
        return points;
    }
}
