package com.formawerk.workorder.web;

import com.formawerk.common.*;
import java.util.*;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.web.bind.annotation.*;

@RestController
public class DiscoveryController {
  private final DiscoveryClient discovery;

  public DiscoveryController(DiscoveryClient discovery) {
    this.discovery = discovery;
  }

  @GetMapping("/governance/instances")
  public Object instances() {
    Map<String, Object> result = new LinkedHashMap<>();
    for (String name :
        List.of(
            "service-dealer",
            "service-catalog",
            "service-material",
            "service-workorder",
            "api-gateway"))
      result.put(
          name,
          discovery.getInstances(name).stream()
              .map(i -> Map.of("host", i.getHost(), "port", i.getPort()))
              .toList());
    return Api.ok(result);
  }
}
