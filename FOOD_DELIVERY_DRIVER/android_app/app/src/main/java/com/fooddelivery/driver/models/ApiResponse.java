package com.fooddelivery.driver.models;

public class ApiResponse<T> {
    private boolean success;
    private String message;
    private T data;

    public boolean isSuccess() { return success; }
    public String getMessage() { return message != null ? message : ""; }
    public T getData() { return data; }
}
