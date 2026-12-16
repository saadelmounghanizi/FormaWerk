package com.formawerk.workorder.domain;

import com.formawerk.common.BusinessException;
import java.util.*;

public enum OrderState {
  DRAFT,
  QUOTED,
  RESERVED,
  IN_PRODUCTION,
  QUALITY_CHECK,
  REWORK,
  READY_TO_SHIP,
  SHIPPED,
  INSTALLED,
  SETTLED,
  ON_HOLD,
  CANCELLED;

  public boolean permits(OrderState to) {
    return switch (this) {
      case DRAFT -> Set.of(QUOTED, CANCELLED).contains(to);
      case QUOTED -> Set.of(RESERVED, CANCELLED).contains(to);
      case RESERVED -> Set.of(IN_PRODUCTION, ON_HOLD, CANCELLED).contains(to);
      case IN_PRODUCTION -> Set.of(QUALITY_CHECK, ON_HOLD).contains(to);
      case QUALITY_CHECK -> Set.of(READY_TO_SHIP, REWORK).contains(to);
      case REWORK -> Set.of(QUALITY_CHECK, CANCELLED).contains(to);
      case READY_TO_SHIP -> to == SHIPPED;
      case SHIPPED -> to == INSTALLED;
      case INSTALLED -> to == SETTLED;
      case ON_HOLD -> Set.of(RESERVED, CANCELLED).contains(to);
      case SETTLED, CANCELLED -> false;
    };
  }

  public static void check(String from, String to) {
    if (!valueOf(from).permits(valueOf(to)))
      throw new BusinessException(40001, "Transition not permitted");
  }
}
