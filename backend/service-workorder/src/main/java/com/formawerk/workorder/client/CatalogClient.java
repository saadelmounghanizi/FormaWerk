package com.formawerk.workorder.client;

import com.formawerk.common.*;
import java.util.*;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "service-catalog")
public interface CatalogClient {
  @PostMapping("/catalog/configure")
  Api<Map<String, Object>> configure(@RequestBody Spec s);

  @PostMapping("/catalog/quote")
  Api<Map<String, Object>> quote(@RequestBody Spec s);

  @GetMapping("/catalog/configuration")
  Api<Object> configuration();

  @GetMapping("/catalog/templates")
  Api<Object> templates();

  @GetMapping("/catalog/lb/port")
  Api<Object> port();
}
