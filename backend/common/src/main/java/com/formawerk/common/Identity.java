package com.formawerk.common;

import jakarta.servlet.http.HttpServletRequest;
import java.util.*;
import org.springframework.web.context.request.*;

public record Identity(long id, String role, long dealership, String caller) {
  public static Identity current() {
    HttpServletRequest r =
        ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
    return new Identity(
        Long.parseLong(r.getHeader("X-Account")),
        r.getHeader("X-Role"),
        Long.parseLong(r.getHeader("X-Dealership")),
        r.getHeader("X-Caller"));
  }

  public void require(String... roles) {
    if (!Arrays.asList(roles).contains(role))
      throw new BusinessException(40301, "Role not permitted");
  }

  public void internal() {
    if (!"service-workorder".equals(caller))
      throw new BusinessException(40301, "Service operation only");
  }

  public void dealership(long value) {
    if (role.startsWith("DEALER") && value != dealership)
      throw new BusinessException(40301, "Dealer access denied");
  }
}
