package com.formawerk.gateway;

import com.formawerk.common.Security;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import org.springframework.cloud.gateway.filter.*;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class TokenFilter implements GlobalFilter, Ordered {
  public int getOrder() {
    return -100;
  }

  public Mono<Void> filter(ServerWebExchange e, GatewayFilterChain c) {
    String p = e.getRequest().getURI().getPath();
    var b = e.getRequest().mutate();
    b.headers(
        h -> {
          new ArrayList<>(h.keySet())
              .stream().filter(k -> k.toLowerCase().startsWith("x-")).forEach(h::remove);
        });
    if (e.getRequest().getMethod().name().equals("OPTIONS")
        || p.equals("/service-dealer/auth/login")
        || p.equals("/service-dealer/auth/demo-accounts"))
      return c.filter(e.mutate().request(b.build()).build());
    try {
      String auth = e.getRequest().getHeaders().getFirst("Authorization");
      if (auth == null || !auth.startsWith("Bearer ")) throw new IllegalArgumentException();
      var claims = Security.parse(auth.substring(7));
      String id = claims.getSubject(),
          role = claims.get("role", String.class),
          dealer = "" + claims.get("dealership"),
          time = "" + Instant.now().getEpochSecond(),
          caller = "api-gateway";
      b.headers(
          h -> {
            h.remove("Authorization");
            h.set("X-Account", id);
            h.set("X-Role", role);
            h.set("X-Dealership", dealer);
            h.set("X-Time", time);
            h.set("X-Caller", caller);
            h.set("X-Signature", Security.sign(id, role, dealer, time, caller));
          });
      return c.filter(e.mutate().request(b.build()).build());
    } catch (Exception ex) {
      e.getResponse().getHeaders().set("Content-Type", "application/json");
      return e.getResponse()
          .writeWith(
              Mono.just(
                  e.getResponse()
                      .bufferFactory()
                      .wrap(
                          "{\"code\":40101,\"message\":\"Not signed in or token expired\",\"data\":null}"
                              .getBytes(StandardCharsets.UTF_8))));
    }
  }
}
