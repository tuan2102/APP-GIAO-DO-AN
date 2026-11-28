package com.fooddelivery.driver.map;

import com.google.android.gms.maps.model.LatLng;
import java.util.List;

/**
 * Bản đồ dùng chung cho app, có 2 cách hiển thị:
 *  - GoogleAppMap: Google Maps (khi đã khai báo MAPS_API_KEY)
 *  - OsmAppMap   : OpenStreetMap miễn phí (khi chưa có key)
 * Màn hình chỉ làm việc với interface này nên không cần biết đang dùng loại nào.
 */
public interface AppMap {
    int MARKER_RESTAURANT = 1;
    int MARKER_CUSTOMER = 2;

    interface OnMarkerInfoClickListener {
        void onMarkerInfoClick(Object tag);
    }

    /** true nếu đang dùng Google Maps, false nếu OpenStreetMap */
    boolean isGoogle();

    /** Hiện chấm vị trí tài xế (gọi sau khi đã có quyền vị trí) */
    void enableMyLocation();

    void moveCamera(LatLng center, float zoom);

    /** Thu phóng để thấy hết các điểm, chừa lề cho các thẻ phủ trên bản đồ */
    void fitBounds(List<LatLng> points, int paddingPx);

    /** Phần bản đồ bị thẻ che ở trên / dưới (px) */
    void setPadding(int topPx, int bottomPx);

    void addMarker(LatLng position, String title, String snippet, int type, Object tag, boolean showInfo);

    void clearMarkers();

    /** Vẽ đường đi (thay đường cũ). dashed = nét đứt khi chỉ là đường chim bay */
    void drawRoute(List<LatLng> points, boolean dashed);

    /** Vòng tròn bán kính quét đơn (thay vòng cũ) */
    void drawCircle(LatLng center, double radiusMeters);

    void setOnMarkerInfoClickListener(OnMarkerInfoClickListener listener);

    void onResume();

    void onPause();

    void onDestroy();
}
