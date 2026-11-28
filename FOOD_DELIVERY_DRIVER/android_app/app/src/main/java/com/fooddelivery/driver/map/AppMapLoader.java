package com.fooddelivery.driver.map;

import android.content.Context;
import android.widget.FrameLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import com.fooddelivery.driver.utils.MapsConfig;
import com.google.android.gms.maps.SupportMapFragment;

/**
 * Chọn loại bản đồ:
 *  - Có MAPS_API_KEY trong local.properties -> Google Maps
 *  - Chưa có key                            -> OpenStreetMap (miễn phí)
 */
public final class AppMapLoader {
    public interface OnMapReady {
        void onMapReady(AppMap map);
    }

    private AppMapLoader() {}

    /**
     * @param fragmentManager getSupportFragmentManager() (Activity) hoặc getChildFragmentManager() (Fragment)
     * @param container       FrameLayout trống để đặt bản đồ vào (cần có id)
     */
    public static void load(Context context, FragmentManager fragmentManager, FrameLayout container,
                            OnMapReady callback) {
        if (MapsConfig.isApiKeyConfigured(context)) {
            Fragment existing = fragmentManager.findFragmentById(container.getId());
            SupportMapFragment mapFragment;
            if (existing instanceof SupportMapFragment) {
                mapFragment = (SupportMapFragment) existing;
            } else {
                mapFragment = SupportMapFragment.newInstance();
                fragmentManager.beginTransaction().replace(container.getId(), mapFragment).commit();
            }
            mapFragment.getMapAsync(googleMap -> callback.onMapReady(new GoogleAppMap(context, googleMap)));
        } else {
            callback.onMapReady(OsmAppMap.create(context, container));
        }
    }
}
