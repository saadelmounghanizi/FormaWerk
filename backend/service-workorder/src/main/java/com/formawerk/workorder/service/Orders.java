package com.formawerk.workorder.service;

import com.formawerk.common.*;
import com.formawerk.workorder.client.*;
import java.math.*;
import java.security.MessageDigest;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import java.util.function.Supplier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class Orders implements org.springframework.boot.ApplicationRunner {
  private final org.springframework.transaction.support.TransactionTemplate tx;
  private final JdbcTemplate db;
  private final CatalogClient catalog;
  private final MaterialClient material;
  private final DealerClient dealer;
  private final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(Orders.class);

  public Orders(
      JdbcTemplate db,
      CatalogClient catalog,
      MaterialClient material,
      DealerClient dealer,
      org.springframework.transaction.PlatformTransactionManager manager) {
    this.tx = new org.springframework.transaction.support.TransactionTemplate(manager);
    this.db = db;
    this.catalog = catalog;
    this.material = material;
    this.dealer = dealer;
  }

  public void run(org.springframework.boot.ApplicationArguments args) {
    for (int d = 0; d < 90; d++)
      for (String line : List.of("A", "B"))
        db.update(
            "INSERT INTO production_slot(line,work_date,capacity,used) VALUES(?,?,8,0)",
            line,
            LocalDate.now().plusDays(d));
  }

  private <T> T call(String order, String callee, Supplier<Api<T>> action) {
    long started = System.nanoTime();
    String outcome = "FAIL";
    try {
      Api<T> r = action.get();
      if (r.code() != 0) throw new BusinessException(r.code(), r.message());
      outcome = "OK";
      return r.data();
    } catch (BusinessException e) {
      throw e;
    } catch (Exception e) {
      throw new BusinessException(50301, "Downstream unavailable; retry shortly");
    } finally {
      log.info(
          "orderId={} caller=service-workorder callee={} durationMs={} outcome={}",
          order,
          callee,
          (System.nanoTime() - started) / 1000000,
          outcome);
    }
  }

  public synchronized Map<String, Object> quote(Spec s) {
    Identity.current().require("DEALER_SALES", "DEALER_MANAGER");
    s.validate();
    String id = "Q-" + UUID.randomUUID();
    var configured = call(id, "service-catalog/configure", () -> catalog.configure(s));
    var q = new HashMap<>(call(id, "service-catalog/quote", () -> catalog.quote(s)));
    Object batches =
        call(
            id,
            "service-material/availability",
            () -> material.availability(Json.write(configured.get("bom"))));
    slot(s);
    q.put("batches", batches);
    q.put("id", id);
    Instant expiry = Instant.parse(q.get("expiresAt").toString());
    db.update(
        "INSERT INTO quote VALUES(?,?,?,?,?)",
        id,
        Identity.current().dealership(),
        Json.write(s),
        Json.write(q),
        Timestamp.from(expiry));
    return q;
  }

  private void slot(Spec s) {
    Integer left =
        db.queryForObject(
            "SELECT COALESCE(MAX(capacity-used),0) FROM production_slot WHERE line=? AND work_date=?",
            Integer.class,
            s.line(),
            s.workDate());
    if (left == null || left <= 0)
      throw new BusinessException(40902, "No production slot; choose another date or line");
  }

  private String key(long dealerId, Spec s) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(
                      (dealerId
                              + "|"
                              + s.templateCode()
                              + "|"
                              + s.length()
                              + "|"
                              + s.width()
                              + "|"
                              + s.height()
                              + "|"
                              + new TreeMap<>(s.options())
                              + "|"
                              + s.serviceLevel()
                              + "|"
                              + s.zone()
                              + "|"
                              + s.line()
                              + "|"
                              + s.workDate())
                          .getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  public synchronized Object place(String quoteId) {
    Identity i = Identity.current();
    i.require("DEALER_SALES", "DEALER_MANAGER");
    var qr = db.queryForList("SELECT * FROM quote WHERE id=?", quoteId);
    if (qr.isEmpty()) throw new BusinessException(40001, "Quote not found");
    var q = qr.get(0);
    i.dealership(((Number) q.get("DEALER_ID")).longValue());
    Spec s = Json.read(text(q.get("SPECIFICATION_JSON")), Spec.class);
    String hash = key(i.dealership(), s);
    var existing = db.queryForList("SELECT * FROM work_order WHERE idempotency=?", hash);
    if (!existing.isEmpty() && !"ON_HOLD".equals(existing.get(0).get("STATE")))
      return detail("" + existing.get(0).get("ID"));
    if (((Timestamp) q.get("EXPIRES_AT")).toInstant().isBefore(Instant.now()))
      throw new BusinessException(40905, "Quote expired; request a new quote");
    Map<String, Object> quote = Json.read(text(q.get("DETAIL_JSON")), Map.class);
    Map<String, Object> price = (Map<String, Object>) quote.get("price");
    BigDecimal total = new BigDecimal(price.get("total").toString()),
        deposit = new BigDecimal(quote.get("deposit").toString());
    String id = existing.isEmpty() ? "FW-" + UUID.randomUUID() : "" + existing.get(0).get("ID"),
        op = UUID.randomUUID().toString();
    if (!existing.isEmpty() && !compensate(existing.get(0)))
      throw new BusinessException(50301, "Previous compensation pending; retry later");
    if (existing.isEmpty())
      db.update(
          "INSERT INTO work_order(id,dealer_id,template_code,specification_json,state,price,lead_time,delivery_date,deposit,quote_expiry,detail_json,idempotency,operation_id,line,work_date,hold_expiry) VALUES(?,?,?,?,'ON_HOLD',?,?,?,?,?,?,?,?,?,?,?)",
          id,
          i.dealership(),
          s.templateCode(),
          Json.write(s),
          total,
          quote.get("leadDays"),
          LocalDate.parse(quote.get("deliveryDate").toString()),
          deposit,
          q.get("EXPIRES_AT"),
          Json.write(quote),
          hash,
          op,
          s.line(),
          s.workDate(),
          Timestamp.from(Instant.now().plusSeconds(900)));
    else
      db.update(
          "UPDATE work_order SET operation_id=?,hold_expiry=?,specification_json=?,price=?,deposit=?,detail_json=?,lead_time=?,delivery_date=?,line=?,work_date=?,quote_expiry=? WHERE id=?",
          op,
          Timestamp.from(Instant.now().plusSeconds(900)),
          Json.write(s),
          total,
          deposit,
          Json.write(quote),
          quote.get("leadDays"),
          LocalDate.parse(quote.get("deliveryDate").toString()),
          s.line(),
          s.workDate(),
          q.get("EXPIRES_AT"),
          id);
    try {
      var config = call(id, "service-catalog/configure", () -> catalog.configure(s));
      call(
          id,
          "service-material/availability",
          () -> material.availability(Json.write(config.get("bom"))));
      Object reserved =
          call(
              id,
              "service-material/reserve",
              () -> material.reserve(Map.of("operationId", op, "lines", config.get("bom"))));
      tx.executeWithoutResult(
          status -> {
            if (db.update(
                    "UPDATE production_slot SET used=used+1 WHERE line=? AND work_date=? AND used<capacity",
                    s.line(),
                    s.workDate())
                != 1) throw new BusinessException(40902, "No production slot; material released");
            db.update("UPDATE work_order SET capacity_bound=TRUE WHERE id=?", id);
          });
      call(id, "service-dealer/balance", () -> dealer.balance(i.dealership()));
      call(
          id,
          "service-dealer/record",
          () ->
              dealer.record(
                  Map.of(
                      "operationId",
                      op,
                      "orderId",
                      id,
                      "dealerId",
                      i.dealership(),
                      "amount",
                      deposit)));
      quote.put("reservation", reserved);
      db.update(
          "UPDATE work_order SET state='RESERVED',hold_expiry=NULL,detail_json=? WHERE id=?",
          Json.write(quote),
          id);
      db.update("DELETE FROM order_material WHERE order_id=?", id);
      for (Object obj : (List<?>) reserved) {
        Map<?, ?> r = (Map<?, ?>) obj;
        db.update(
            "INSERT INTO order_material(order_id,material_batch_code,quantity,state) VALUES(?,?,?,'RESERVED')",
            id,
            r.get("BATCH_CODE"),
            r.get("QUANTITY"));
      }
      stamp(id, "RESERVED", "Material, capacity and deposit bound");
      return detail(id);
    } catch (Exception e) {
      compensate(row(id));
      if (e instanceof BusinessException b) throw b;
      throw new BusinessException(50301, "Order could not be bound; compensation scheduled");
    }
  }

  private boolean compensate(Map<String, Object> r) {
    String id = "" + r.get("ID"), op = "" + r.get("OPERATION_ID");
    boolean done = true;
    try {
      call(id, "service-material/release", () -> material.release(Map.of("operationId", op)));
    } catch (Exception e) {
      done = false;
    }
    try {
      call(id, "service-dealer/refund", () -> dealer.refund(Map.of("operationId", op)));
    } catch (Exception e) {
      done = false;
    }
    if (Boolean.TRUE.equals(r.get("CAPACITY_BOUND"))) {
      tx.executeWithoutResult(
          status -> {
            if (db.update(
                    "UPDATE work_order SET capacity_bound=FALSE WHERE id=? AND capacity_bound=TRUE",
                    id)
                == 1)
              db.update(
                  "UPDATE production_slot SET used=used-1 WHERE line=? AND work_date=? AND used>0",
                  r.get("LINE"),
                  r.get("WORK_DATE"));
          });
    }
    db.update(
        "UPDATE work_order SET state='ON_HOLD',hold_expiry=? WHERE id=?",
        done ? null : Timestamp.from(Instant.now().plusSeconds(10)),
        id);
    return done;
  }

  @Scheduled(fixedDelay = 10000)
  public synchronized void expire() {
    for (var r :
        db.queryForList(
            "SELECT * FROM work_order WHERE state='ON_HOLD' AND hold_expiry<CURRENT_TIMESTAMP"))
      if (compensate(r)) stamp("" + r.get("ID"), "ON_HOLD", "Expired hold compensated");
  }

  public List<Map<String, Object>> list() {
    Identity i = Identity.current();
    String where = i.role().startsWith("DEALER") ? " WHERE dealer_id=" + i.dealership() : "";
    return db.queryForList(
        "SELECT id,dealer_id,template_code,state,price,deposit,delivery_date,line,work_date,amendments,cutting FROM work_order"
            + where
            + " ORDER BY created_at DESC");
  }

  private Map<String, Object> row(String id) {
    var rows = db.queryForList("SELECT * FROM work_order WHERE id=?", id);
    if (rows.isEmpty()) throw new BusinessException(40001, "Order not found");
    return rows.get(0);
  }

  public Map<String, Object> detail(String id) {
    var r = row(id);
    Identity.current().dealership(((Number) r.get("DEALER_ID")).longValue());
    Map<String, Object> result = new HashMap<>(Json.read(text(r.get("DETAIL_JSON")), Map.class));
    result.put("order", clean(r));
    result.put(
        "milestones", db.queryForList("SELECT * FROM milestone WHERE order_id=? ORDER BY id", id));
    result.put("reworkSlots", db.queryForList("SELECT * FROM rework_slot WHERE order_id=?", id));
    result.put("materials", db.queryForList("SELECT * FROM order_material WHERE order_id=?", id));
    result.put(
        "capacity",
        db.queryForList(
            "SELECT * FROM production_slot WHERE line=? AND work_date=?",
            r.get("LINE"),
            r.get("WORK_DATE")));
    return result;
  }

  private Map<String, Object> clean(Map<String, Object> r) {
    var c = new HashMap<>(r);
    c.remove("SPECIFICATION_JSON");
    c.remove("DETAIL_JSON");
    c.remove("IDEMPOTENCY");
    return c;
  }

  private String text(Object o) {
    try {
      return o instanceof java.sql.Clob c ? c.getSubString(1, (int) c.length()) : o.toString();
    } catch (Exception e) {
      throw new IllegalArgumentException();
    }
  }

  private void stamp(String id, String type, String note) {
    String owner;
    try {
      owner = "" + Identity.current().id();
    } catch (Exception e) {
      owner = "SYSTEM";
    }
    db.update(
        "INSERT INTO milestone(order_id,type,owner,note) VALUES(?,?,?,?)", id, type, owner, note);
  }

  private void transition(String id, String expected, String next, String note) {
    com.formawerk.workorder.domain.OrderState.check(expected, next);
    if (db.update("UPDATE work_order SET state=? WHERE id=? AND state=?", next, id, expected) != 1)
      throw new BusinessException(40001, "Transition not permitted from current state");
    stamp(id, next, note);
  }

  public synchronized Object release(String id) {
    Identity.current().require("WORKSHOP_PLANNER");
    var r = row(id);
    if (!"RESERVED".equals(r.get("STATE")))
      throw new BusinessException(40001, "Only reserved orders may be released");
    call(
        id,
        "service-material/issue",
        () -> material.issue(Map.of("operationId", "" + r.get("OPERATION_ID"))));
    db.update("UPDATE work_order SET cutting=TRUE WHERE id=?", id);
    db.update("UPDATE order_material SET state='ISSUED' WHERE order_id=?", id);
    transition(id, "RESERVED", "IN_PRODUCTION", "Cutting started; amendment window closed");
    return detail(id);
  }

  public synchronized Object milestone(String id, String action, String note) {
    Identity.current().require("PRODUCTION_SUPERVISOR");
    if ("assembly".equals(action)) {
      transition(id, "IN_PRODUCTION", "QUALITY_CHECK", note);
    } else if ("rework-complete".equals(action)) {
      transition(id, "REWORK", "QUALITY_CHECK", note);
      db.update("UPDATE rework_slot SET state='COMPLETED' WHERE order_id=? AND state='BOOKED'", id);
    } else if ("packing".equals(action)) {
      var r = row(id);
      if (!"QUALITY_CHECK".equals(r.get("STATE"))
          || db.queryForObject(
                  "SELECT COUNT(*) FROM milestone WHERE order_id=? AND type='QUALITY_PASSED'",
                  Integer.class,
                  id)
              == 0) throw new BusinessException(40001, "Quality must pass before packing");
      call(
          id,
          "service-material/finish",
          () ->
              material.finish(
                  Map.of("operationId", "" + r.get("OPERATION_ID"), "state", "CONSUMED")));
      db.update("UPDATE order_material SET state='CONSUMED' WHERE order_id=?", id);
      stamp(id, "PACKED", note);
      transition(id, "QUALITY_CHECK", "READY_TO_SHIP", note);
    } else if ("cutting".equals(action)) {
      if (!"IN_PRODUCTION".equals(row(id).get("STATE")))
        throw new BusinessException(40001, "Release to production first");
      stamp(id, "CUTTING", note);
    } else throw new BusinessException(40001, "Unknown milestone");
    return detail(id);
  }

  public synchronized Object quality(String id, boolean passed, String note) {
    Identity.current().require("WORKSHOP_PLANNER", "PRODUCTION_SUPERVISOR");
    var r = row(id);
    if (!"QUALITY_CHECK".equals(r.get("STATE")))
      throw new BusinessException(40001, "Order not awaiting quality check");
    if (passed) {
      stamp(id, "QUALITY_PASSED", note);
    } else {
      var slots =
          db.queryForList(
              "SELECT * FROM production_slot WHERE line=? AND work_date>=CURRENT_DATE AND used<capacity ORDER BY work_date LIMIT 1",
              r.get("LINE"));
      if (slots.isEmpty()) throw new BusinessException(40902, "No rework slot on the same line");
      var s = slots.get(0);
      if (db.update(
              "UPDATE production_slot SET used=used+1 WHERE id=? AND used<capacity", s.get("ID"))
          != 1) throw new BusinessException(40902, "Rework slot taken; retry");
      db.update(
          "INSERT INTO rework_slot(order_id,slot_id,manufacturing_value) VALUES(?,?,0)",
          id,
          s.get("ID"));
      transition(
          id,
          "QUALITY_CHECK",
          "REWORK",
          note + "; same line slot " + s.get("WORK_DATE") + "; additional manufacturing value 0");
    }
    return detail(id);
  }

  public synchronized Object ship(String id, String action, String note) {
    Identity.current().require("WORKSHOP_PLANNER");
    switch (action) {
      case "ship" -> {
        if (db.queryForObject(
                "SELECT COUNT(*) FROM milestone WHERE order_id=? AND type='PACKED'",
                Integer.class,
                id)
            == 0) throw new BusinessException(40001, "Confirm packing first");
        transition(id, "READY_TO_SHIP", "SHIPPED", note);
      }
      case "install" -> transition(id, "SHIPPED", "INSTALLED", note);
      case "settle" -> {
        var r = row(id);
        if (!"INSTALLED".equals(r.get("STATE")))
          throw new BusinessException(40001, "Install before settlement");
        call(
            id,
            "service-dealer/invoice",
            () ->
                dealer.invoice(
                    Map.of(
                        "operationId",
                        "" + r.get("OPERATION_ID"),
                        "orderId",
                        id,
                        "dealerId",
                        r.get("DEALER_ID"),
                        "amount",
                        r.get("PRICE"),
                        "specificationJson",
                        r.get("SPECIFICATION_JSON"))));
        transition(id, "INSTALLED", "SETTLED", note);
      }
      default -> throw new BusinessException(40001, "Unknown shipping action");
    }
    return detail(id);
  }

  public synchronized Object cancel(String id) {
    Identity i = Identity.current();
    i.require("DEALER_SALES", "DEALER_MANAGER", "WORKSHOP_PLANNER");
    var r = row(id);
    i.dealership(((Number) r.get("DEALER_ID")).longValue());
    if (Boolean.TRUE.equals(r.get("CUTTING"))) {
      if (!"REWORK".equals(r.get("STATE")))
        throw new BusinessException(40904, "Cutting started; cancellation and refund unavailable");
      call(id, "service-dealer/forfeit", () -> dealer.forfeit(Map.of("orderId", id)));
      call(
          id,
          "service-material/scrap",
          () ->
              material.finish(
                  Map.of("operationId", "" + r.get("OPERATION_ID"), "state", "SCRAPPED")));
      db.update("UPDATE order_material SET state='SCRAPPED' WHERE order_id=?", id);
      tx.executeWithoutResult(
          status -> {
            for (var slot :
                db.queryForList(
                    "SELECT * FROM rework_slot WHERE order_id=? AND state='BOOKED' FOR UPDATE",
                    id)) {
              db.update(
                  "UPDATE production_slot SET used=used-1 WHERE id=? AND used>0",
                  slot.get("SLOT_ID"));
              db.update("UPDATE rework_slot SET state='RELEASED' WHERE id=?", slot.get("ID"));
            }
          });
      transition(
          id,
          "REWORK",
          "CANCELLED",
          "Rework cancelled; deposit forfeited and issued material scrapped");
      return detail(id);
    }
    if (!List.of("RESERVED", "ON_HOLD", "QUOTED", "DRAFT").contains(r.get("STATE")))
      throw new BusinessException(40001, "Cannot cancel this state");
    if (!compensate(r))
      throw new BusinessException(50301, "Cancellation compensation pending; retry shortly");
    transition(id, "ON_HOLD", "CANCELLED", "Deposit refunded; material and capacity released");
    return detail(id);
  }

  public synchronized Object amend(String id, Spec s) {
    Identity.current().require("DEALER_MANAGER");
    var r = row(id);
    Identity.current().dealership(((Number) r.get("DEALER_ID")).longValue());
    if (Boolean.TRUE.equals(r.get("CUTTING")) || ((Number) r.get("AMENDMENTS")).intValue() >= 2)
      throw new BusinessException(40904, "Amendment window closed or two free amendments used");
    if (!"RESERVED".equals(r.get("STATE")))
      throw new BusinessException(40001, "Only reserved orders can be amended");
    Map<String, Object> q = quote(s);
    if (!compensate(r))
      throw new BusinessException(50301, "Amendment waiting for compensation; retry later");
    String hash = key(((Number) r.get("DEALER_ID")).longValue(), s);
    db.update("UPDATE work_order SET idempotency=? WHERE id=?", hash, id);
    place(q.get("id").toString());
    db.update("UPDATE work_order SET amendments=amendments+1 WHERE id=?", id);
    stamp(id, "AMENDED", "Specification repriced; no amendment fee");
    return detail(id);
  }

  public Object board(LocalDate date) {
    return db.queryForList("SELECT * FROM production_slot WHERE work_date=? ORDER BY line", date);
  }

  public synchronized Object capacity(long id, int capacity) {
    Identity.current().require("WORKSHOP_PLANNER");
    if (capacity < 0
        || db.update(
                "UPDATE production_slot SET capacity=? WHERE id=? AND used<=?",
                capacity,
                id,
                capacity)
            != 1) throw new BusinessException(40902, "Capacity cannot be below booked slots");
    return Map.of("updated", true);
  }
}
