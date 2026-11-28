package com.fooddelivery.driver.map;

import android.content.Context;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import com.fooddelivery.driver.R;
import com.google.android.gms.maps.model.LatLng;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;
import org.osmdroid.views.overlay.Polyline;
import org.osmdroid.views.overlay.infowindow.InfoWindow;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

/** Bản đồ OpenStreetMap miễn phí (dùng khi chưa có Google Maps API key) */
public class OsmAppMap implements AppMap {
    private final Context context;
    private final MapView mapView;
    private final List<Marker> markers = new ArrayList<>();
    private Polyline route;
    private Polygon circle;
    private MyLocationNewOverlay myLocation;
    private OnMarkerInfoClickListener markerInfoClickListener;
    private int padTop, padBottom;

    /** Tạo bản đồ OpenStreetMap và gắn vào container */
    public static OsmAppMap create(Context context, FrameLayout container) {
        Context app = context.getApplicationContext();
        IConfigurationProvider config = Configuration.getInstance();
        config.load(app, app.getSharedPreferences("osmdroid", Context.MODE_PRIVATE));
        config.setUserAgentValue(app.getPackageName()); // bắt buộc theo quy định dùng bản đồ OSM
        File base = new File(app.getCacheDir(), "osmdroid");
        config.setOsmdroidBasePath(base);
        config.setOsmdroidTileCache(new File(base, "tiles"));

        MapView mapView = new MapView(context);
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.setTilesScaledToDpi(true);
        mapView.setMinZoomLevel(4.0);
        mapView.setMaxZoomLevel(19.0);
        mapView.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT);

        container.removeAllViews();
        container.addView(mapView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return new OsmAppMap(context, mapView);
    }

    private OsmAppMap(Context context, MapView mapView) {
        this.context = context;
        this.mapView = mapView;
    }

    @Override public boolean isGoogle() { return false; }

    @Override
    public void enableMyLocation() {
        if (myLocation != null) return;
        myLocation = new MyLocationNewOverlay(new GpsMyLocationProvider(context), mapView);
        myLocation.enableMyLocation();
        mapView.getOverlays().add(myLocation);
        mapView.invalidate();
    }

    @Override
    public void moveCamera(LatLng center, float zoom) {
        mapView.getController().setZoom((double) zoom);
        mapView.getController().setCenter(toGeo(center));
    }

    @Override
    public void fitBounds(List<LatLng> points, int paddingPx) {
        if (points == null || points.isEmpty()) return;
        mapView.post(() -> {
            if (points.size() == 1) {
                mapView.getController().animateTo(toGeo(points.get(0)), 16.0, 600L);
                return;
            }
            List<GeoPoint> geo = new ArrayList<>();
            for (LatLng p : points) geo.add(toGeo(p));
            BoundingBox box = BoundingBox.fromGeoPoints(geo);

            // Nới khung theo phần bị thẻ che ở trên/dưới để đường đi nằm trọn vùng nhìn thấy
            int width = mapView.getWidth();
            int usableHeight = mapView.getHeight() - padTop - padBottom - 2 * paddingPx;
            int usableWidth = width - 2 * paddingPx;
            if (usableHeight > 50 && usableWidth > 50) {
                double latPerPx = Math.max(box.getLatitudeSpan(), 0.002) / usableHeight;
                double lonPerPx = Math.max(box.getLongitudeSpanWithDateLine(), 0.002) / usableWidth;
                box = new BoundingBox(
                        box.getLatNorth() + (padTop + paddingPx) * latPerPx,
                        box.getLonEast() + paddingPx * lonPerPx,
                        box.getLatSouth() - (padBottom + paddingPx) * latPerPx,
                        box.getLonWest() - paddingPx * lonPerPx);
            }
            mapView.zoomToBoundingBox(box, true, 0);
        });
    }

    @Override
    public void setPadding(int topPx, int bottomPx) {
        padTop = topPx;
        padBottom = bottomPx;
    }

    @Override
    public void addMarker(LatLng position, String title, String snippet, int type, Object tag, boolean showInfo) {
        Marker marker = new Marker(mapView);
        marker.setPosition(toGeo(position));
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marker.setTitle(title);
        marker.setSnippet(snippet);
        marker.setIcon(pin(type == MARKER_CUSTOMER ? MapColors.CUSTOMER : MapColors.RESTAURANT));
        marker.setRelatedObject(tag);
        // Chạm lần 1: hiện thông tin; chạm lần 2: mở chi tiết (nếu có)
        marker.setOnMarkerClickListener((m, map) -> {
            if (m.isInfoWindowShown()) {
                m.closeInfoWindow();
                if (markerInfoClickListener != null && m.getRelatedObject() != null) {
                    markerInfoClickListener.onMarkerInfoClick(m.getRelatedObject());
                }
            } else {
                InfoWindow.closeAllInfoWindowsOn(map);
                m.showInfoWindow();
            }
            return true;
        });
        mapView.getOverlays().add(marker);
        markers.add(marker);
        mapView.invalidate();
        if (showInfo) mapView.post(marker::showInfoWindow);
    }

    @Override
    public void clearMarkers() {
        for (Marker m : markers) {
            m.closeInfoWindow();
            mapView.getOverlays().remove(m);
        }
        markers.clear();
        mapView.invalidate();
    }

    @Override
    public void drawRoute(List<LatLng> points, boolean dashed) {
        if (route != null) mapView.getOverlays().remove(route);
        List<GeoPoint> geo = new ArrayList<>();
        for (LatLng p : points) geo.add(toGeo(p));

        route = new Polyline(mapView);
        route.setPoints(geo);
        Paint paint = route.getOutlinePaint();
        paint.setColor(dashed ? Color.GRAY : MapColors.ROUTE);
        paint.setStrokeWidth(dp(6));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        if (dashed) paint.setPathEffect(new DashPathEffect(new float[]{dp(10), dp(8)}, 0));

        // Đường đi nằm dưới ghim và chấm vị trí
        mapView.getOverlays().add(circle != null ? 1 : 0, route);
        mapView.invalidate();
    }

    @Override
    public void drawCircle(LatLng center, double radiusMeters) {
        if (circle != null) mapView.getOverlays().remove(circle);
        circle = new Polygon(mapView);
        circle.setPoints(Polygon.pointsAsCircle(toGeo(center), radiusMeters));
        circle.getFillPaint().setColor(MapColors.CIRCLE_FILL);
        circle.getOutlinePaint().setColor(MapColors.CIRCLE_STROKE);
        circle.getOutlinePaint().setStrokeWidth(dp(2));
        circle.setInfoWindow(null);
        circle.setOnClickListener((polygon, map, eventPos) -> false); // không chặn thao tác chạm
        mapView.getOverlays().add(0, circle); // nằm dưới cùng
        mapView.invalidate();
    }

    @Override
    public void setOnMarkerInfoClickListener(OnMarkerInfoClickListener listener) {
        markerInfoClickListener = listener;
    }

    @Override
    public void onResume() {
        mapView.onResume();
        if (myLocation != null) myLocation.enableMyLocation();
    }

    @Override
    public void onPause() {
        if (myLocation != null) myLocation.disableMyLocation();
        mapView.onPause();
    }

    @Override
    public void onDestroy() {
        mapView.onDetach();
    }

    private Drawable pin(int color) {
        Drawable d = ContextCompat.getDrawable(context, R.drawable.ic_map_pin);
        if (d == null) return null;
        d = DrawableCompat.wrap(d.mutate());
        DrawableCompat.setTint(d, color);
        return d;
    }

    private static GeoPoint toGeo(LatLng p) {
        return new GeoPoint(p.latitude, p.longitude);
    }

    private float dp(int value) {
        return value * context.getResources().getDisplayMetrics().density;
    }
}
