package com.formawerk.common;

import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
public class Errors {
  @ExceptionHandler(BusinessException.class)
  public Api<Object> business(BusinessException e) {
    return Api.error(e.code, e.getMessage());
  }

  @ExceptionHandler({
    IllegalArgumentException.class,
    org.springframework.http.converter.HttpMessageNotReadableException.class
  })
  public Api<Object> invalid(Exception e) {
    return Api.error(40001, "Invalid request fields");
  }

  @ExceptionHandler(Exception.class)
  public Api<Object> other(Exception e) {
    org.slf4j.LoggerFactory.getLogger(Errors.class)
        .error("Request failed: {}", e.getClass().getSimpleName());
    return Api.error(50301, "Service busy; retry shortly");
  }
}
