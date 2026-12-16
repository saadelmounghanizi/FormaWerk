package com.formawerk.catalog.web;

import com.formawerk.catalog.service.ConfigurationAdmin;
import com.formawerk.common.*;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/catalog/configuration")
public class AdminController {
  private final ConfigurationAdmin c;

  public AdminController(ConfigurationAdmin c) {
    this.c = c;
  }

  @GetMapping
  public Object read() {
    return Api.ok(c.read());
  }

  @PostMapping
  public Object update(@RequestBody Map<String, String> values) {
    return Api.ok(c.update(values));
  }
}
