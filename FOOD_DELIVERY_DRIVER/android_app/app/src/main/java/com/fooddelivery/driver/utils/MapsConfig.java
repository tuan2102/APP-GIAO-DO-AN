package com.fooddelivery.driver.utils;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import java.security.MessageDigest;

/** Thông tin cấu hình Google Maps: API key (từ local.properties) và chữ ký của app */
public final class MapsConfig {
    private static final String META_API_KEY = "com.google.android.geo.API_KEY";
    private static String cachedCertSha1;

    private MapsConfig() {}

    /** API key đã khai báo trong local.properties, hoặc null nếu chưa có */
    public static String getApiKey(Context context) {
        try {
            ApplicationInfo info = context.getPackageManager()
                    .getApplicationInfo(context.getPackageName(), PackageManager.GET_META_DATA);
            String key = info.metaData != null ? info.metaData.getString(META_API_KEY) : null;
            if (key == null) return null;
            key = key.trim();
            if (key.isEmpty() || key.startsWith("YOUR_") || key.startsWith("MISSING_")) return null;
            return key;
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean isApiKeyConfigured(Context context) {
        return getApiKey(context) != null;
    }

    /**
     * SHA-1 chứng chỉ ký app (chữ in hoa, không dấu ":").
     * Gửi kèm header X-Android-Cert khi gọi Routes API để key giới hạn theo app vẫn dùng được.
     */
    @SuppressWarnings("deprecation")
    public static String getSigningCertSha1(Context context) {
        if (cachedCertSha1 != null) return cachedCertSha1;
        try {
            PackageManager pm = context.getPackageManager();
            Signature[] signatures;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageInfo info = pm.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
                signatures = info.signingInfo.hasMultipleSigners()
                        ? info.signingInfo.getApkContentsSigners()
                        : info.signingInfo.getSigningCertificateHistory();
            } else {
                PackageInfo info = pm.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNATURES);
                signatures = info.signatures;
            }
            if (signatures == null || signatures.length == 0) return "";

            byte[] digest = MessageDigest.getInstance("SHA-1").digest(signatures[0].toByteArray());
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) hex.append(String.format("%02X", b));
            cachedCertSha1 = hex.toString();
            return cachedCertSha1;
        } catch (Exception e) {
            return "";
        }
    }
}
