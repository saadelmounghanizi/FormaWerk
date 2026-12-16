package com.formawerk.workorder.client;

import com.formawerk.common.*;
import feign.RequestInterceptor;
import java.time.Instant;
import org.springframework.context.annotation.*;

@Configuration
public class ClientSecurity {
  @Bean
  RequestInterceptor identity() {
    return r -> {
      Identity i;
      try {
        i = Identity.current();
      } catch (Exception e) {
        i = new Identity(0, "SYSTEM", 0, "service-workorder");
      }
      String id = "" + i.id(),
          role = i.role(),
          dealer = "" + i.dealership(),
          time = "" + Instant.now().getEpochSecond(),
          caller = "service-workorder";
      r.header("X-Account", id);
      r.header("X-Role", role);
      r.header("X-Dealership", dealer);
      r.header("X-Time", time);
      r.header("X-Caller", caller);
      r.header("X-Signature", Security.sign(id, role, dealer, time, caller));
    };
  }
}
