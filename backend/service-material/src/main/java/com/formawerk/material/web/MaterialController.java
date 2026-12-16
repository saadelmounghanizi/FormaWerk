package com.formawerk.material.web;

import com.formawerk.common.*;
import com.formawerk.material.service.Stock;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/material")
public class MaterialController {
  private final Stock s;

  public MaterialController(Stock s) {
    this.s = s;
  }

  @GetMapping("/inventory")
  public Object inventory() {
    Identity.current().require("WORKSHOP_PLANNER", "PRODUCTION_SUPERVISOR", "OPERATIONS_ADMIN");
    return Api.ok(s.inventory());
  }

  @GetMapping("/availability")
  public Object availability(@RequestParam String bom) {
    return Api.ok(s.preview(Arrays.asList(Json.read(bom, Stock.Line[].class))));
  }

  @PostMapping("/reserve")
  public Object reserve(@RequestBody Stock.Request r) {
    return Api.ok(s.reserve(r));
  }

  @PostMapping("/release")
  public Object release(@RequestBody Map<String, String> r) {
    return Api.ok(s.release(r.get("operationId")));
  }

  @PostMapping("/issue")
  public Object issue(@RequestBody Map<String, String> r) {
    return Api.ok(s.issue(r.get("operationId")));
  }

  @PostMapping("/finish")
  public Object finish(@RequestBody Map<String, String> r) {
    return Api.ok(s.finish(r.get("operationId"), r.get("state")));
  }

  @GetMapping("/movements")
  public Object movements() {
    return Api.ok(s.movements());
  }
}
