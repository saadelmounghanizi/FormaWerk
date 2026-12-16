package com.formawerk.workorder.service;

import com.alibaba.csp.sentinel.*;
import com.alibaba.csp.sentinel.slots.block.*;
import com.alibaba.csp.sentinel.slots.block.degrade.*;
import com.alibaba.csp.sentinel.slots.block.flow.*;
import com.formawerk.common.*;
import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.function.Supplier;
import org.springframework.stereotype.Service;

@Service
public class Governance {
  @PostConstruct
  public void init() {
    FlowRule order = new FlowRule("place-order");
    order.setGrade(RuleConstant.FLOW_GRADE_QPS);
    order.setCount(20);
    FlowRule probe = new FlowRule("fallback-probe");
    probe.setGrade(RuleConstant.FLOW_GRADE_QPS);
    probe.setCount(10);
    FlowRuleManager.loadRules(List.of(order, probe));
    DegradeRule breaker = new DegradeRule("fallback-probe");
    breaker.setGrade(RuleConstant.DEGRADE_GRADE_EXCEPTION_COUNT);
    breaker.setCount(2);
    breaker.setTimeWindow(10);
    breaker.setMinRequestAmount(2);
    breaker.setStatIntervalMs(10000);
    DegradeRule orderBreaker = new DegradeRule("place-order");
    orderBreaker.setGrade(RuleConstant.DEGRADE_GRADE_EXCEPTION_RATIO);
    orderBreaker.setCount(0.5);
    orderBreaker.setTimeWindow(10);
    orderBreaker.setMinRequestAmount(5);
    DegradeRuleManager.loadRules(List.of(breaker, orderBreaker));
  }

  public Object guarded(String resource, Supplier<Object> action) {
    Entry entry = null;
    try {
      entry = SphU.entry(resource);
      return action.get();
    } catch (BlockException e) {
      throw new BusinessException(
          e instanceof DegradeException ? 50301 : 42901, "Service busy; retry shortly");
    } catch (BusinessException e) {
      if (e.code == 50301) Tracer.trace(e);
      throw e;
    } finally {
      if (entry != null) entry.exit();
    }
  }

  public Object probe(boolean fail) {
    return guarded(
        "fallback-probe",
        () -> {
          if (fail)
            throw new BusinessException(50301, "Downstream unavailable; retry in ten seconds");
          return Map.of("available", true);
        });
  }
}
