package com.formawerk.common;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public record Spec(
    String templateCode,
    BigDecimal length,
    BigDecimal width,
    BigDecimal height,
    Map<String, String> options,
    String serviceLevel,
    String zone,
    String line,
    LocalDate workDate) {
  public void validate() {
    if (templateCode == null
        || length == null
        || width == null
        || height == null
        || options == null
        || zone == null
        || line == null
        || workDate == null
        || !("STANDARD".equals(serviceLevel) || "EXPRESS".equals(serviceLevel))
        || length.signum() <= 0
        || width.signum() <= 0
        || height.signum() <= 0
        || length.compareTo(new BigDecimal("500")) > 0
        || width.compareTo(new BigDecimal("300")) > 0
        || height.compareTo(new BigDecimal("300")) > 0
        || workDate.isBefore(LocalDate.now()))
      throw new BusinessException(
          40001, "Complete dimensions, options, service, zone and future production date");
  }
}
