package com.fooddelivery.driver.utils;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import okhttp3.ResponseBody;
import retrofit2.Response;

public final class ApiUtils {
    private ApiUtils() {}

    /**
     * Lấy câu thông báo lỗi ("message") mà backend trả về, ví dụ:
     * "Bạn cần bấm "Đã đến quán" trước khi xác nhận lấy món."
     * Không đọc được thì trả về fallback.
     */
    public static String getErrorMessage(Response<?> response, String fallback) {
        if (response == null) return fallback;
        try (ResponseBody body = response.errorBody()) {
            if (body == null) return fallback;
            JsonElement json = JsonParser.parseString(body.string());
            if (json.isJsonObject()) {
                JsonObject obj = json.getAsJsonObject();
                if (obj.has("message") && !obj.get("message").isJsonNull()) {
                    return obj.get("message").getAsString();
                }
            }
        } catch (Exception ignored) {
            // body không phải JSON -> dùng fallback
        }
        return fallback;
    }
}
