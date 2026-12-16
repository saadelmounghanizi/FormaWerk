package com.formawerk.workorder.client;

import com.formawerk.common.*;
import java.util.*;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "service-material")
public interface MaterialClient {
  @GetMapping("/material/availability")
  Api<Object> availability(@RequestParam("bom") String bom);

  @PostMapping("/material/reserve")
  Api<Object> reserve(@RequestBody Map<String, Object> r);

  @PostMapping("/material/release")
  Api<Object> release(@RequestBody Map<String, String> r);

  @PostMapping("/material/finish")
  Api<Object> finish(@RequestBody Map<String, String> r);

  @PostMapping("/material/issue")
  Api<Object> issue(@RequestBody Map<String, String> r);
}
