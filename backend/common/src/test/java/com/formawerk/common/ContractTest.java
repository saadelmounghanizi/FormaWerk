package com.formawerk.common;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ContractTest {
  @Test
  void incompleteSpecificationRejected() {
    var s =
        new Spec(
            "TABLE",
            BigDecimal.ZERO,
            BigDecimal.ONE,
            BigDecimal.ONE,
            Map.of(),
            "STANDARD",
            "LOCAL",
            "A",
            LocalDate.now());
    assertEquals(40001, assertThrows(BusinessException.class, s::validate).code);
  }

  @Test
  void bomMetadataCanCrossBoundaries() {
    record Line(String materialCode, BigDecimal quantity) {}
    var line =
        Json.read(
            "{\"materialCode\":\"BOARD_OAK\",\"quantity\":4.32,\"wastePercent\":8}", Line.class);
    assertEquals(new BigDecimal("4.32"), line.quantity());
  }

  @Test
  void validSpecificationAccepted() {
    new Spec(
            "TABLE",
            new BigDecimal("180"),
            new BigDecimal("90"),
            new BigDecimal("75"),
            Map.of("finish", "oak", "legs", "black", "upholstery", "none"),
            "STANDARD",
            "LOCAL",
            "A",
            LocalDate.now())
        .validate();
  }
}
