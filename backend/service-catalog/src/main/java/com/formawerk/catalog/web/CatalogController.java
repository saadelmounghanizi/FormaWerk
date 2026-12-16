package com.formawerk.catalog.web;

import com.formawerk.catalog.service.*;
import com.formawerk.common.*;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/catalog")
public class CatalogController {
  @org.springframework.beans.factory.annotation.Autowired
  private org.springframework.cache.CacheManager cache;

  private final Catalog c;
  private final Rates r;

  @org.springframework.beans.factory.annotation.Value("${server.port}")
  private int port;

  public CatalogController(Catalog c, Rates r) {
    this.c = c;
    this.r = r;
  }

  @GetMapping("/templates")
  public Object templates() {
    var items = c.templates();
    items.forEach(t -> t.setBasePrice(r.base(t.getCode())));
    return Api.ok(items);
  }

  @GetMapping("/templates/{code}")
  public Object detail(@PathVariable String code) {
    return Api.ok(c.detail(code));
  }

  @PostMapping("/configure")
  public Object configure(@RequestBody Spec s) {
    boolean hit = cache.getCache("configuration").get(s.toString()) != null;
    var result = new HashMap<String, Object>(c.configure(s));
    result.put("cacheHit", hit);
    org.slf4j.LoggerFactory.getLogger(CatalogController.class)
        .info("CACHE_{} configuration", hit ? "HIT" : "MISS");
    return Api.ok(result);
  }

  @PostMapping("/quote")
  public Object quote(@RequestBody Spec s) {
    return Api.ok(c.quote(s, c.configure(s)));
  }

  @GetMapping("/lb/port")
  public Object port() {
    return Api.ok(Map.of("service", "service-catalog", "port", port));
  }

  @GetMapping("/rates")
  public Object rates() {
    return Api.ok(r.values());
  }
}
