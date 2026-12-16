package com.formawerk.gateway;

import java.util.*;
import org.springframework.cloud.gateway.route.*;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.*;
import org.springframework.web.cors.*;
import org.springframework.web.cors.reactive.CorsWebFilter;

@Configuration
public class Routes {
  @Bean
  RouteLocator gatewayRoutes(RouteLocatorBuilder b) {
    var r = b.routes();
    for (String s : List.of("dealer", "catalog", "material", "workorder"))
      r.route(
          s,
          p ->
              p.path("/service-" + s + "/**")
                  .filters(f -> f.stripPrefix(1))
                  .uri("lb://service-" + s));
    return r.build();
  }

  @Bean
  CorsWebFilter cors() {
    CorsConfiguration c = new CorsConfiguration();
    c.setAllowedOrigins(List.of("http://localhost:5173", "http://127.0.0.1:5173"));
    c.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
    c.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept-Language"));
    var s = new org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource();
    s.registerCorsConfiguration("/**", c);
    return new CorsWebFilter(s);
  }
}
