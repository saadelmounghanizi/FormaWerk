package com.formawerk.workorder.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class OrderStateTest {
  @Test
  void terminalStatesRejectEveryTransition() {
    for (var to : OrderState.values()) {
      assertFalse(OrderState.SETTLED.permits(to));
      assertFalse(OrderState.CANCELLED.permits(to));
    }
  }

  @Test
  void cuttingClosesCancellation() {
    assertFalse(OrderState.IN_PRODUCTION.permits(OrderState.CANCELLED));
    assertTrue(OrderState.RESERVED.permits(OrderState.CANCELLED));
  }

  @Test
  void reworkReturnsThroughQuality() {
    assertTrue(OrderState.QUALITY_CHECK.permits(OrderState.REWORK));
    assertTrue(OrderState.REWORK.permits(OrderState.QUALITY_CHECK));
    assertFalse(OrderState.REWORK.permits(OrderState.SHIPPED));
  }
}
