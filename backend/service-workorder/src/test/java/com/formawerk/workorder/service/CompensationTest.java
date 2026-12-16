package com.formawerk.workorder.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.formawerk.common.*;
import com.formawerk.workorder.client.*;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

class CompensationTest {
  JdbcTemplate db;
  MaterialClient material;
  DealerClient dealer;
  Orders orders;

  @BeforeEach
  void setup() {
    var ds =
        new DriverManagerDataSource(
            "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
    new ResourceDatabasePopulator(new ClassPathResource("schema.sql")).execute(ds);
    db = new JdbcTemplate(ds);
    material = mock(MaterialClient.class);
    dealer = mock(DealerClient.class);
    orders =
        new Orders(
            db,
            mock(CatalogClient.class),
            material,
            dealer,
            new org.springframework.jdbc.datasource.DataSourceTransactionManager(ds));
    db.update(
        "INSERT INTO production_slot(line,work_date,capacity,used) VALUES('A',CURRENT_DATE,8,1)");
    db.update(
        "INSERT INTO work_order(id,state,operation_id,line,work_date,capacity_bound,hold_expiry) VALUES('expired','ON_HOLD','op-expired','A',CURRENT_DATE,TRUE,?)",
        Timestamp.from(Instant.now().minusSeconds(901)));
  }

  @Test
  void fifteenMinuteHoldUsesSharedCompensation() {
    when(material.release(anyMap())).thenReturn(Api.ok(Map.of("released", true)));
    when(dealer.refund(anyMap())).thenReturn(Api.ok(Map.of("state", "VOID")));
    orders.expire();
    assertEquals(0, db.queryForObject("SELECT used FROM production_slot", Integer.class));
    assertNull(db.queryForObject("SELECT hold_expiry FROM work_order", Timestamp.class));
    verify(material).release(Map.of("operationId", "op-expired"));
    verify(dealer).refund(Map.of("operationId", "op-expired"));
    orders.expire();
    verifyNoMoreInteractions(material, dealer);
  }

  @Test
  void unavailableProviderRetainsCompensationForRetry() {
    when(material.release(anyMap())).thenThrow(new RuntimeException("timeout"));
    when(dealer.refund(anyMap())).thenReturn(Api.ok(Map.of()));
    orders.expire();
    assertNotNull(db.queryForObject("SELECT hold_expiry FROM work_order", Timestamp.class));
    assertEquals(0, db.queryForObject("SELECT used FROM production_slot", Integer.class));
    doReturn(Api.ok(Map.of())).when(material).release(anyMap());
    db.update("UPDATE work_order SET hold_expiry=?", Timestamp.from(Instant.now().minusSeconds(1)));
    orders.expire();
    assertNull(db.queryForObject("SELECT hold_expiry FROM work_order", Timestamp.class));
    assertEquals(0, db.queryForObject("SELECT used FROM production_slot", Integer.class));
  }

  @Test
  void expiredQuoteRejectedBeforeProviderCalls() {
    var request = new org.springframework.mock.web.MockHttpServletRequest();
    request.addHeader("X-Account", "3");
    request.addHeader("X-Role", "DEALER_SALES");
    request.addHeader("X-Dealership", "3");
    request.addHeader("X-Caller", "api-gateway");
    org.springframework.web.context.request.RequestContextHolder.setRequestAttributes(
        new org.springframework.web.context.request.ServletRequestAttributes(request));
    try {
      var spec =
          new Spec(
              "TABLE",
              new java.math.BigDecimal("180"),
              new java.math.BigDecimal("90"),
              new java.math.BigDecimal("75"),
              Map.of("finish", "oak", "legs", "black", "upholstery", "none"),
              "STANDARD",
              "LOCAL",
              "A",
              LocalDate.now());
      db.update(
          "INSERT INTO quote VALUES(?,?,?,?,?)",
          "old-quote",
          3,
          Json.write(spec),
          "{}",
          Timestamp.from(Instant.now().minusSeconds(86400)));
      assertEquals(
          40905, assertThrows(BusinessException.class, () -> orders.place("old-quote")).code);
      verifyNoInteractions(material, dealer);
    } finally {
      org.springframework.web.context.request.RequestContextHolder.resetRequestAttributes();
    }
  }
}
