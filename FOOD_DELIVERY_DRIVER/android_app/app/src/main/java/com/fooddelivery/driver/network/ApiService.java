package com.fooddelivery.driver.network;

import com.fooddelivery.driver.models.ApiResponse;
import com.fooddelivery.driver.models.EarningsResponse;
import com.google.gson.JsonObject;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    // ===== AUTH =====
    @POST("auth/login")
    Call<ApiResponse<JsonObject>> login(@Body JsonObject body);

    @POST("auth/register")
    Call<ApiResponse<JsonObject>> register(@Body JsonObject body);

    @GET("auth/me")
    Call<ApiResponse<JsonObject>> getMe();

    // ===== DRIVER =====
    @GET("driver/dashboard")
    Call<ApiResponse<JsonObject>> getDashboard();

    @GET("driver/profile")
    Call<ApiResponse<JsonObject>> getProfile();

    @PUT("driver/profile")
    Call<ApiResponse<JsonObject>> updateProfile(@Body JsonObject body);

    @Multipart
    @PUT("driver/avatar")
    Call<ApiResponse<JsonObject>> updateAvatar(@Part MultipartBody.Part avatar);

    @PUT("driver/online-status")
    Call<ApiResponse<JsonObject>> toggleOnlineStatus(@Body JsonObject body);

    // ===== ORDERS =====
    @GET("orders/available")
    Call<ApiResponse<JsonObject>> getAvailableOrders();

    // Đơn chờ nhận trong bán kính radiusKm quanh vị trí tài xế (gần nhất trước)
    @GET("orders/available")
    Call<ApiResponse<JsonObject>> getNearbyOrders(@Query("lat") double lat,
                                                  @Query("lng") double lng,
                                                  @Query("radius_km") double radiusKm);

    @GET("orders/my-orders")
    Call<ApiResponse<JsonObject>> getMyActiveOrders();

    @GET("orders/history")
    Call<ApiResponse<JsonObject>> getOrderHistory(@Query("page") int page, @Query("limit") int limit);

    @GET("orders/{id}")
    Call<ApiResponse<JsonObject>> getOrderById(@Path("id") int orderId);

    @POST("orders/{id}/accept")
    Call<ApiResponse<JsonObject>> acceptOrder(@Path("id") int orderId);

    @POST("orders/{id}/reject")
    Call<ApiResponse<JsonObject>> rejectOrder(@Path("id") int orderId, @Body JsonObject body);

    @PUT("orders/{id}/status")
    Call<ApiResponse<JsonObject>> updateOrderStatus(@Path("id") int orderId, @Body JsonObject body);

    // Tài xế báo đã đến quán
    @POST("orders/{id}/arrived")
    Call<ApiResponse<JsonObject>> arriveAtRestaurant(@Path("id") int orderId);

    // Ảnh món ăn + xác nhận đã đủ món -> đơn chuyển sang "Đang giao"
    @Multipart
    @POST("orders/{id}/pickup")
    Call<ApiResponse<JsonObject>> confirmPickup(@Path("id") int orderId, @Part MultipartBody.Part photo);

    // ===== DELIVERY CONFIRMATION =====
    @Multipart
    @POST("delivery/{orderId}/confirm")
    Call<ApiResponse<JsonObject>> confirmDelivery(
            @Path("orderId") int orderId,
            @Part MultipartBody.Part photo,
            @Part("otp_code") RequestBody otpCode,
            @Part("note") RequestBody note
    );

    // ===== EARNINGS =====
    @GET("earnings/summary")
    Call<ApiResponse<EarningsResponse.SummaryData>> getEarningsSummary();

    @GET("earnings/daily-chart")
    Call<ApiResponse<JsonObject>> getDailyChart();

    @GET("earnings/history")
    Call<ApiResponse<JsonObject>> getEarningsHistory(@Query("page") int page);

    // ===== NOTIFICATIONS =====
    @GET("notifications")
    Call<ApiResponse<JsonObject>> getNotifications();

    @PUT("notifications/{id}/read")
    Call<ApiResponse<JsonObject>> markNotificationRead(@Path("id") int id);

    @PUT("notifications/read-all")
    Call<ApiResponse<JsonObject>> markAllNotificationsRead();

    // ===== CHATBOT AI =====
    @POST("chat/message")
    Call<ApiResponse<JsonObject>> sendChatMessage(@Body JsonObject body);

    @GET("chat/history")
    Call<ApiResponse<JsonObject>> getChatHistory(@Query("session_id") String sessionId);

    @DELETE("chat/history")
    Call<ApiResponse<JsonObject>> clearChatHistory(@Query("session_id") String sessionId);
}
