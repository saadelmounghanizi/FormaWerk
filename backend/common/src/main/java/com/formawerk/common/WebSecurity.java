package com.formawerk.common;

import jakarta.servlet.http.*;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.*;
import org.springframework.web.servlet.config.annotation.*;

@Configuration
public class WebSecurity implements WebMvcConfigurer {
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(
        new HandlerInterceptor() {
          public boolean preHandle(
              HttpServletRequest r, HttpServletResponse response, Object handler) throws Exception {
            if ("OPTIONS".equals(r.getMethod())
                || r.getRequestURI().equals("/auth/login")
                || r.getRequestURI().equals("/auth/demo-accounts")
                || r.getRequestURI().equals("/actuator/health")) return true;
            if (!Security.verify(
                r.getHeader("X-Account"),
                r.getHeader("X-Role"),
                r.getHeader("X-Dealership"),
                r.getHeader("X-Time"),
                r.getHeader("X-Caller"),
                r.getHeader("X-Signature"))) {
              response.setContentType("application/json");
              response
                  .getWriter()
                  .write(
                      "{\"code\":40101,\"message\":\"Not signed in or token expired\",\"data\":null}");
              return false;
            }
            return true;
          }
        });
  }
}
