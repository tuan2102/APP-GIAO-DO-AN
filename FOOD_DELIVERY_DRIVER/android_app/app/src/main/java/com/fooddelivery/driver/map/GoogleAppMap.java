package com.fooddelivery.driver.map;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import androidx.core.content.ContextCompat;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.Circle;
import com.google.android.gms.maps.model.CircleOptions;
import com.google.android.gms.maps.model.Dash;
import com.google.android.gms.maps.model.Gap;
import com.google.android.gms.maps.model.JointType;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.gms.maps.model.RoundCap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Bản đồ Google Maps (dùng khi đã có MAPS_API_KEY) */
public class GoogleAppMap implements AppMap {
    private final Context context;
    private final GoogleMap map;
    private final List<Marker> markers = new ArrayList<>();
    private Polyline route;
    private Circle circle;

    public GoogleAppMap(Context context, GoogleMap map) {
        this.context = context;
        this.map = map;
        map.getUiSettings().setZoomControlsEnabled(true);
        map.getUiSettings().setMapToolbarEnabled(false);
    }

    @Override public boolean isGoogle() { return true; }

    @SuppressLint("MissingPermission")
    @Override
    public void enableMyLocation() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            map.setMyLocationEnabled(true);
        }
    }

    @Override
    public void moveCamera(LatLng center, float zoom) {
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(center, zoom));
    }

    @Override
    public void fitBounds(List<LatLng> points, int paddingPx) {
        if (points == null || points.isEmpty()) return;
        if (points.size() == 1) {
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(points.get(0), 15f));
            return;
        }
        LatLngBounds.Builder builder = new LatLngBounds.Builder();
        for (LatLng p : points) builder.include(p);
        try {
            map.animateCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), paddingPx));
        } catch (Exception e) {
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(points.get(points.size() - 1), 13f));
        }
    }

    @Override
    public void setPadding(int topPx, int bottomPx) {
        map.setPadding(0, topPx, 0, bottomPx);
    }

    @Override
    public void addMarker(LatLng position, String title, String snippet, int type, Object tag, boolean showInfo) {
        float hue = type == MARKER_CUSTOMER ? BitmapDescriptorFactory.HUE_RED : BitmapDescriptorFactory.HUE_ORANGE;
        Marker marker = map.addMarker(new MarkerOptions()
                .position(position)
                .title(title)
                .snippet(snippet)
                .icon(BitmapDescriptorFactory.defaultMarker(hue)));
        if (marker == null) return;
        marker.setTag(tag);
        markers.add(marker);
        if (showInfo) marker.showInfoWindow();
    }

    @Override
    public void clearMarkers() {
        for (Marker m : markers) m.remove();
        markers.clear();
    }

    @Override
    public void drawRoute(List<LatLng> points, boolean dashed) {
        if (route != null) route.remove();
        float density = context.getResources().getDisplayMetrics().density;
        PolylineOptions options = new PolylineOptions()
                .addAll(points)
                .width(6 * density)
                .color(dashed ? Color.GRAY : MapColors.ROUTE)
                .jointType(JointType.ROUND)
                .startCap(new RoundCap())
                .endCap(new RoundCap());
        if (dashed) options.pattern(Arrays.asList(new Dash(10 * density), new Gap(8 * density)));
        route = map.addPolyline(options);
    }

    @Override
    public void drawCircle(LatLng center, double radiusMeters) {
        if (circle == null) {
            circle = map.addCircle(new CircleOptions()
                    .center(center)
                    .radius(radiusMeters)
                    .strokeWidth(4f)
                    .strokeColor(MapColors.CIRCLE_STROKE)
                    .fillColor(MapColors.CIRCLE_FILL));
        } else {
            circle.setCenter(center);
            circle.setRadius(radiusMeters);
        }
    }

    @Override
    public void setOnMarkerInfoClickListener(OnMarkerInfoClickListener listener) {
        map.setOnInfoWindowClickListener(marker -> {
            if (listener != null && marker.getTag() != null) listener.onMarkerInfoClick(marker.getTag());
        });
    }

    // Vòng đời do SupportMapFragment tự quản lý
    @Override public void onResume() {}
    @Override public void onPause() {}
    @Override public void onDestroy() {}
}
