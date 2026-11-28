package com.fooddelivery.driver.utils;

import android.content.Context;
import android.content.SharedPreferences;
import com.fooddelivery.driver.models.Driver;
import com.google.gson.Gson;

public class SessionManager {
    private final SharedPreferences prefs;
    private final Gson gson;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
        gson = new Gson();
    }

    public void saveSession(String token, Driver driver) {
        prefs.edit()
                .putString(Constants.KEY_TOKEN, token)
                .putString(Constants.KEY_DRIVER_JSON, gson.toJson(driver))
                .apply();
    }

    public void updateDriver(Driver driver) {
        prefs.edit()
                .putString(Constants.KEY_DRIVER_JSON, gson.toJson(driver))
                .apply();
    }

    public String getToken() {
        return prefs.getString(Constants.KEY_TOKEN, null);
    }

    public Driver getDriver() {
        String json = prefs.getString(Constants.KEY_DRIVER_JSON, null);
        if (json == null) return null;
        return gson.fromJson(json, Driver.class);
    }

    public boolean isLoggedIn() {
        String token = getToken();
        return token != null && !token.isEmpty();
    }

    public void logout() {
        prefs.edit().clear().apply();
    }
}
