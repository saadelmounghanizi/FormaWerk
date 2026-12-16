package com.formawerk.workorder.web;

import com.formawerk.common.*;
import com.formawerk.workorder.service.Assistant;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
public class AssistantController {
  private final Assistant a;

  public AssistantController(Assistant a) {
    this.a = a;
  }

  @PostMapping("/assistant/chat")
  public Object chat(@RequestBody Map<String, String> r) {
    return Api.ok(
        a.chat(
            r.get("message"),
            r.get("orderId"),
            r.getOrDefault("language", "English"),
            r.get("action")));
  }
}
