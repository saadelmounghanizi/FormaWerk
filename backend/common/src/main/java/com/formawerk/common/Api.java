package com.formawerk.common;

public record Api<T>(int code, String message, T data) {
  public static <T> Api<T> ok(T data) {
    return new Api<>(0, "OK", data);
  }

  public static Api<Object> error(int code, String message) {
    return new Api<>(code, message, null);
  }
}
