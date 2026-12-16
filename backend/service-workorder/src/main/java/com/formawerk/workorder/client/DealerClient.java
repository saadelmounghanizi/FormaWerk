package com.formawerk.workorder.client;

import com.formawerk.common.*;
import java.util.*;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "service-dealer")
public interface DealerClient {
  @GetMapping("/dealer/{id}/deposit")
  Api<Map<String, Object>> balance(@PathVariable("id") long id);

  @PostMapping("/dealer/deposit/record")
  Api<Object> record(@RequestBody Map<String, Object> r);

  @PostMapping("/dealer/deposit/refund")
  Api<Object> refund(@RequestBody Map<String, String> r);

  @PostMapping("/dealer/deposit/forfeit")
  Api<Object> forfeit(@RequestBody Map<String, String> r);

  @GetMapping("/dealer/{id}/invoices")
  Api<Object> invoices(@PathVariable("id") long id);

  @PostMapping("/dealer/invoice")
  Api<Object> invoice(@RequestBody Map<String, Object> r);
}
