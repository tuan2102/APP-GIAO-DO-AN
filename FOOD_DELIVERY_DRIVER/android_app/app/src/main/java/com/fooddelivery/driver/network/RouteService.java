package com.fooddelivery.driver.network;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import androidx.annotation.NonNull;
import com.fooddelivery.driver.utils.MapsConfig;
import com.fooddelivery.driver.utils.PolylineDecoder;
import com.google.android.gms.maps.model.LatLng;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import okhttp3.Call;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Lấy đường đi:
 *  - Có Google Maps API key -> Google Routes API (cần bật "Routes API" cho key)
 *  - Chưa có key            -> OSRM (OpenStreetMap, miễn phí)
 * Kết quả trả về trên main thread để vẽ lên bản đồ.
 */
public final class RouteService {
    private static final String TAG = "RouteService";
    private static final String ROUTES_URL = "https://routes.googleapis.com/directions/v2:computeRoutes";
    private static final String FIELD_MASK = "routes.distanceMeters,routes.duration,routes.polyline.encodedPolyline";
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private RouteService() {}

    public static final class RouteResult {
        public final List<LatLng> points;
        public final int distanceMeters;
        public final int durationSeconds;

        RouteResult(List<LatLng> points, int distanceMeters, int durationSeconds) {
            this.points = points;
            this.distanceMeters = distanceMeters;
            this.durationSeconds = durationSeconds;
        }
    }

    public interface RouteCallback {
        void onRoute(RouteResult route);
        void onError(String message);
    }

    /** @param vehicleType motorbike / bicycle / car (theo hồ sơ tài xế) */
    public static void fetchRoute(Context context, LatLng origin, LatLng destination,
                                  String vehicleType, RouteCallback callback) {
        Context app = context.getApplicationContext();
        String apiKey = MapsConfig.getApiKey(app);
        if (apiKey == null) {
            // Chưa có Google key -> tìm đường bằng OSRM (dữ liệu OpenStreetMap, miễn phí)
            requestOsrm(origin, destination, callback);
            return;
        }
        request(app, apiKey, origin, destination, travelMode(vehicleType), callback, true);
    }

    /**
     * Tìm đường bằng máy chủ OSRM công cộng (router.project-osrm.org).
     * Máy chủ miễn phí dành cho thử nghiệm, phù hợp đồ án; app thật nên dùng Google Routes API hoặc tự dựng OSRM.
     */
    private static void requestOsrm(LatLng origin, LatLng destination, RouteCallback callback) {
        String url = String.format(Locale.US,
                "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=polyline",
                origin.longitude, origin.latitude, destination.longitude, destination.latitude);
        Request request = new Request.Builder()
                .url(url)
                .header("User-Agent", "FoodDeliveryDriverApp/1.0")
                .build();

        HTTP.newCall(request).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                Log.w(TAG, "Không gọi được OSRM", e);
                postError(callback, "Không có kết nối mạng để tìm đường");
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                try (ResponseBody body = response.body()) {
                    String text = body != null ? body.string() : "";
                    if (response.isSuccessful()) {
                        RouteResult route = parseOsrm(text);
                        if (route != null) {
                            MAIN.post(() -> callback.onRoute(route));
                            return;
                        }
                    }
                    Log.w(TAG, "OSRM lỗi HTTP " + response.code() + ": " + text);
                } catch (Exception e) {
                    Log.w(TAG, "Không đọc được kết quả OSRM", e);
                }
                postError(callback, "Không tìm được đường đi");
            }
        });
    }

    /** Đọc kết quả OSRM: {"code":"Ok","routes":[{"geometry":"...","distance":1234.5,"duration":300.2}]} */
    static RouteResult parseOsrm(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        if (!root.has("code") || !"Ok".equals(root.get("code").getAsString())) return null;
        JsonArray routes = root.getAsJsonArray("routes");
        if (routes == null || routes.size() == 0) return null;
        JsonObject route = routes.get(0).getAsJsonObject();
        List<LatLng> points = PolylineDecoder.decode(route.get("geometry").getAsString());
        if (points.size() < 2) return null;
        int distance = (int) Math.round(route.get("distance").getAsDouble());
        int duration = (int) Math.round(route.get("duration").getAsDouble());
        return new RouteResult(points, distance, duration);
    }

    private static void request(Context app, String apiKey, LatLng origin, LatLng destination,
                                String mode, RouteCallback callback, boolean allowFallbackToDrive) {
        JsonObject body = new JsonObject();
        body.add("origin", waypoint(origin));
        body.add("destination", waypoint(destination));
        body.addProperty("travelMode", mode);
        body.addProperty("languageCode", "vi-VN");
        body.addProperty("units", "METRIC");

        Request.Builder builder = new Request.Builder()
                .url(ROUTES_URL)
                .header("X-Goog-Api-Key", apiKey)
                .header("X-Goog-FieldMask", FIELD_MASK)
                .header("X-Android-Package", app.getPackageName())
                .post(RequestBody.create(body.toString(), JSON));
        String certSha1 = MapsConfig.getSigningCertSha1(app);
        if (!certSha1.isEmpty()) builder.header("X-Android-Cert", certSha1);

        HTTP.newCall(builder.build()).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                Log.w(TAG, "Không gọi được Routes API", e);
                postError(callback, "Không có kết nối mạng để tìm đường");
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                String text = "";
                try (ResponseBody responseBody = response.body()) {
                    text = responseBody != null ? responseBody.string() : "";
                    if (response.isSuccessful()) {
                        RouteResult route = parse(text);
                        if (route != null) {
                            MAIN.post(() -> callback.onRoute(route));
                            return;
                        }
                    }
                } catch (Exception e) {
                    Log.w(TAG, "Không đọc được kết quả Routes API", e);
                }

                Log.w(TAG, "Routes API (" + mode + ") lỗi HTTP " + response.code() + ": " + text);
                int code = response.code();
                // Xe máy (TWO_WHEELER) có thể không hỗ trợ ở vài khu vực -> thử lại với ô tô
                if (allowFallbackToDrive && !"DRIVE".equals(mode) && code != 401 && code != 403) {
                    request(app, apiKey, origin, destination, "DRIVE", callback, false);
                } else if (code == 401 || code == 403) {
                    postError(callback, "API key chưa bật Routes API hoặc sai giới hạn app");
                } else {
                    postError(callback, "Không tìm được đường đi");
                }
            }
        });
    }

    /** Đọc kết quả JSON của Routes API; null nếu không có tuyến đường nào */
    static RouteResult parse(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        JsonArray routes = root.getAsJsonArray("routes");
        if (routes == null || routes.size() == 0) return null;

        JsonObject route = routes.get(0).getAsJsonObject();
        if (!route.has("polyline")) return null;
        String encoded = route.getAsJsonObject("polyline").get("encodedPolyline").getAsString();
        List<LatLng> points = PolylineDecoder.decode(encoded);
        if (points.size() < 2) return null;

        int distance = route.has("distanceMeters") ? route.get("distanceMeters").getAsInt() : 0;
        int duration = route.has("duration") ? parseSeconds(route.get("duration").getAsString()) : 0;
        return new RouteResult(points, distance, duration);
    }

    /** "754s" -> 754 */
    private static int parseSeconds(String value) {
        try {
            return (int) Math.round(Double.parseDouble(value.replace("s", "").trim()));
        } catch (Exception e) {
            return 0;
        }
    }

    private static JsonObject waypoint(LatLng point) {
        JsonObject latLng = new JsonObject();
        latLng.addProperty("latitude", point.latitude);
        latLng.addProperty("longitude", point.longitude);
        JsonObject location = new JsonObject();
        location.add("latLng", latLng);
        JsonObject waypoint = new JsonObject();
        waypoint.add("location", location);
        return waypoint;
    }

    /** Chế độ di chuyển của Routes API theo loại xe của tài xế */
    private static String travelMode(String vehicleType) {
        if ("car".equals(vehicleType)) return "DRIVE";
        if ("bicycle".equals(vehicleType)) return "BICYCLE";
        return "TWO_WHEELER";
    }

    private static void postError(RouteCallback callback, String message) {
        MAIN.post(() -> callback.onError(message));
    }
}
