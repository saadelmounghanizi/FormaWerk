package com.formawerk.dealer.web;

import com.formawerk.common.*;
import com.formawerk.dealer.service.Accounts;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
public class DealerController {
  private final Accounts a;

  public DealerController(Accounts a) {
    this.a = a;
  }

  @GetMapping("/auth/demo-accounts")
  public Object demoAccounts() {
    return Api.ok(a.demoAccounts());
  }

  @PostMapping("/auth/login")
  public Object login(@RequestBody Map<String, String> r) {
    return Api.ok(a.login(r.get("phone"), r.get("password")));
  }

  @GetMapping({"/dealer/{id}", "/dealer/{id}/deposit"})
  public Object profile(@PathVariable long id) {
    return Api.ok(a.profile(id));
  }

  @GetMapping("/dealer/{id}/invoices")
  public Object invoices(@PathVariable long id) {
    return Api.ok(a.invoices(id));
  }

  @PostMapping("/dealer/deposit/record")
  public Object record(@RequestBody Accounts.Money r) {
    return Api.ok(a.record(r));
  }

  @PostMapping("/dealer/deposit/refund")
  public Object refund(@RequestBody Map<String, String> r) {
    return Api.ok(a.refund(r.get("operationId")));
  }

  @PostMapping("/dealer/deposit/forfeit")
  public Object forfeit(@RequestBody Map<String, String> r) {
    return Api.ok(a.forfeit(r.get("orderId")));
  }

  @PostMapping("/dealer/invoice")
  public Object invoice(@RequestBody Accounts.Money r) {
    return Api.ok(a.invoice(r));
  }

  @PostMapping("/dealer/users")
  public Object create(@RequestBody Map<String, Object> r) {
    return Api.ok(a.createUser(r));
  }

  @GetMapping("/dealer")
  public Object all() {
    return Api.ok(a.all());
  }
}
