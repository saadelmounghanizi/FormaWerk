package com.formawerk.workorder.web;

import com.formawerk.common.*;
import com.formawerk.workorder.service.*;
import java.time.LocalDate;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
public class OrderController {
  private final Orders o;
  private final Governance g;

  public OrderController(Orders o, Governance g) {
    this.o = o;
    this.g = g;
  }

  @PostMapping("/quotes")
  public Object quote(@RequestBody Spec s) {
    Identity.current().require("DEALER_SALES");
    return Api.ok(o.quote(s));
  }

  @PostMapping("/orders")
  public Object place(@RequestBody Map<String, String> r) {
    Identity.current().require("DEALER_SALES");
    return Api.ok(g.guarded("place-order", () -> o.place(r.get("quoteId"))));
  }

  @GetMapping("/orders")
  public Object list() {
    return Api.ok(o.list());
  }

  @GetMapping("/orders/{id}")
  public Object detail(@PathVariable String id) {
    return Api.ok(o.detail(id));
  }

  @PostMapping("/orders/{id}/release")
  public Object release(@PathVariable String id) {
    return Api.ok(o.release(id));
  }

  @PostMapping("/orders/{id}/cancel")
  public Object cancel(@PathVariable String id) {
    return Api.ok(o.cancel(id));
  }

  @PostMapping("/orders/{id}/amend")
  public Object amend(@PathVariable String id, @RequestBody Spec s) {
    return Api.ok(o.amend(id, s));
  }

  @PostMapping("/orders/{id}/milestone")
  public Object milestone(@PathVariable String id, @RequestBody Map<String, String> r) {
    return Api.ok(o.milestone(id, r.get("action"), r.getOrDefault("note", "")));
  }

  @PostMapping("/orders/{id}/quality")
  public Object quality(@PathVariable String id, @RequestBody Map<String, Object> r) {
    return Api.ok(
        o.quality(id, Boolean.TRUE.equals(r.get("passed")), "" + r.getOrDefault("note", "")));
  }

  @PostMapping("/orders/{id}/ship")
  public Object ship(@PathVariable String id, @RequestBody Map<String, String> r) {
    return Api.ok(o.ship(id, r.get("action"), r.getOrDefault("note", "")));
  }

  @GetMapping("/lines/{date}")
  public Object board(@PathVariable String date) {
    return Api.ok(o.board(LocalDate.parse(date)));
  }

  @PostMapping("/lines/{id}/capacity")
  public Object capacity(@PathVariable long id, @RequestBody Map<String, Integer> r) {
    return Api.ok(o.capacity(id, r.get("capacity")));
  }

  @GetMapping("/orders/degrade/{fail}")
  public Object probe(@PathVariable boolean fail) {
    return Api.ok(g.probe(fail));
  }
}
