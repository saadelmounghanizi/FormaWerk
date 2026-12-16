package com.formawerk.material.service;

import com.formawerk.common.*;
import com.formawerk.material.domain.*;
import com.formawerk.material.repository.*;
import java.math.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Stock implements org.springframework.boot.ApplicationRunner {
  private final JdbcTemplate db;
  private final BatchMapper mapper;

  public Stock(JdbcTemplate db, BatchMapper mapper) {
    this.db = db;
    this.mapper = mapper;
  }

  public void run(org.springframework.boot.ApplicationArguments args) {
    String[] materials = {
      "BOARD_OAK", "BOARD_WALNUT", "BOARD_IVORY", "FABRIC_LINEN", "HARDWARE_BRASS", "HARDWARE_BLACK"
    };
    for (int i = 0; i < 18; i++) {
      MaterialBatch b = new MaterialBatch();
      b.setCode("MB-" + (i + 1));
      b.setMaterialCode(materials[i % 6]);
      b.setBatch("LOT-" + (i / 6 + 1));
      b.setColourCode(materials[i % 6]);
      b.setIntakeDate(java.time.LocalDate.now().minusDays(10 + i));
      b.setQuantity(new BigDecimal(i % 6 == 2 ? (i < 6 ? "3" : "0") : "1000"));
      b.setReserved(BigDecimal.ZERO);
      b.setState("AVAILABLE");
      mapper.insert(b);
    }
  }

  public record Line(String materialCode, BigDecimal quantity) {}

  public record Request(String operationId, List<Line> lines) {}

  public Object inventory() {
    return mapper.selectList(null);
  }

  public List<Map<String, Object>> preview(List<Line> lines) {
    if (lines == null || lines.isEmpty()) throw new BusinessException(40001, "BOM required");
    Map<String, BigDecimal> totals = new LinkedHashMap<>();
    for (Line l : lines) {
      if (l.quantity() == null || l.quantity().signum() <= 0)
        throw new BusinessException(40001, "Invalid quantity");
      totals.merge(l.materialCode(), l.quantity(), BigDecimal::add);
    }
    lines = totals.entrySet().stream().map(e -> new Line(e.getKey(), e.getValue())).toList();
    List<Map<String, Object>> result = new ArrayList<>();
    for (Line l : lines) {
      if (l.quantity() == null || l.quantity().signum() <= 0)
        throw new BusinessException(40001, "Invalid material quantity");
      var batches =
          db.queryForList(
              "SELECT *,quantity-reserved AS available FROM material_batch WHERE material_code=? AND quantity-reserved>=? ORDER BY intake_date,code",
              l.materialCode(),
              l.quantity());
      if (batches.isEmpty())
        throw new BusinessException(
            40901, "Material shortage: " + l.materialCode() + "; next intake unconfirmed");
      var chosen = new HashMap<>(batches.get(0));
      chosen.put("required", l.quantity());
      result.add(chosen);
    }
    return result;
  }

  @Transactional
  public Object reserve(Request r) {
    Identity.current().internal();
    var old = db.queryForList("SELECT * FROM reservation WHERE operation_id=?", r.operationId());
    if (!old.isEmpty()) {
      if (old.stream().anyMatch(x -> "RELEASED".equals(x.get("STATE"))))
        throw new BusinessException(40901, "Reservation already released");
      return old;
    }
    var lines = preview(r.lines());
    for (var l : lines) {
      String code = "" + l.get("CODE");
      BigDecimal q = (BigDecimal) l.get("required");
      if (db.update(
              "UPDATE material_batch SET reserved=reserved+? WHERE code=? AND quantity-reserved>=?",
              q,
              code,
              q)
          != 1) throw new BusinessException(40901, "Material changed; retry quotation");
      db.update("INSERT INTO reservation VALUES(?,?,?,'RESERVED')", r.operationId(), code, q);
      movement(r.operationId(), code, q, "RESERVED");
    }
    return db.queryForList("SELECT * FROM reservation WHERE operation_id=?", r.operationId());
  }

  @Transactional
  public Object release(String operation) {
    Identity.current().internal();
    var rows =
        db.queryForList("SELECT * FROM reservation WHERE operation_id=? FOR UPDATE", operation);
    for (var r : rows)
      if ("RESERVED".equals(r.get("STATE"))) {
        db.update(
            "UPDATE material_batch SET reserved=reserved-? WHERE code=?",
            r.get("QUANTITY"),
            r.get("BATCH_CODE"));
        db.update(
            "UPDATE reservation SET state='RELEASED' WHERE operation_id=? AND batch_code=?",
            operation,
            r.get("BATCH_CODE"));
        movement(operation, "" + r.get("BATCH_CODE"), (BigDecimal) r.get("QUANTITY"), "RELEASED");
      }
    return Map.of("released", true);
  }

  @Transactional
  public Object issue(String operation) {
    Identity.current().internal();
    var rows =
        db.queryForList("SELECT * FROM reservation WHERE operation_id=? FOR UPDATE", operation);
    if (rows.isEmpty()) throw new BusinessException(40901, "Reservation missing");
    for (var r : rows)
      if ("RESERVED".equals(r.get("STATE"))) {
        db.update(
            "UPDATE material_batch SET quantity=quantity-?,reserved=reserved-? WHERE code=?",
            r.get("QUANTITY"),
            r.get("QUANTITY"),
            r.get("BATCH_CODE"));
        db.update(
            "UPDATE reservation SET state='ISSUED' WHERE operation_id=? AND batch_code=?",
            operation,
            r.get("BATCH_CODE"));
        movement(operation, "" + r.get("BATCH_CODE"), (BigDecimal) r.get("QUANTITY"), "ISSUED");
      }
    return Map.of("issued", true);
  }

  @Transactional
  public Object finish(String operation, String state) {
    Identity.current().internal();
    if (!List.of("CONSUMED", "SCRAPPED").contains(state))
      throw new BusinessException(40001, "Invalid material state");
    for (var r :
        db.queryForList(
            "SELECT * FROM reservation WHERE operation_id=? AND state='ISSUED' FOR UPDATE",
            operation)) {
      db.update(
          "UPDATE reservation SET state=? WHERE operation_id=? AND batch_code=?",
          state,
          operation,
          r.get("BATCH_CODE"));
      movement(operation, "" + r.get("BATCH_CODE"), (BigDecimal) r.get("QUANTITY"), state);
    }
    return Map.of("state", state);
  }

  private void movement(String op, String code, BigDecimal q, String kind) {
    db.update(
        "INSERT INTO movement(operation_id,batch_code,quantity,kind) VALUES(?,?,?,?)",
        op,
        code,
        q,
        kind);
  }

  public Object movements() {
    Identity.current().require("WORKSHOP_PLANNER", "PRODUCTION_SUPERVISOR", "OPERATIONS_ADMIN");
    return db.queryForList("SELECT * FROM movement ORDER BY id DESC");
  }
}
