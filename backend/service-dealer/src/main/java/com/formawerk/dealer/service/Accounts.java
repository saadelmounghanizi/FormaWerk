package com.formawerk.dealer.service;

import com.formawerk.common.*;
import com.formawerk.dealer.domain.*;
import com.formawerk.dealer.repository.*;
import java.math.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Accounts implements org.springframework.boot.ApplicationRunner {
  private final DealerMapper mapper;
  private final JdbcTemplate db;
  private final BCryptPasswordEncoder hash = new BCryptPasswordEncoder();

  public Accounts(DealerMapper mapper, JdbcTemplate db) {
    this.mapper = mapper;
    this.db = db;
  }

  public void run(org.springframework.boot.ApplicationArguments args) {
    String password = System.getenv("FORMAWERK_DEMO_PASSWORD");
    if (password == null || password.length() < 12)
      throw new IllegalStateException("Set FORMAWERK_DEMO_PASSWORD (12+ characters)");
    String[] phones = {
      "13800000001", "13800000002", "13900000001", "13900000002", "13900000003", "13800000003"
    };
    String[] roles = {
      "OPERATIONS_ADMIN",
      "WORKSHOP_PLANNER",
      "DEALER_SALES",
      "DEALER_MANAGER",
      "DEALER_SALES",
      "PRODUCTION_SUPERVISOR"
    };
    String[] names = {
      "Operations administrator",
      "Workshop planner",
      "Oak & Form Studio",
      "Northline Interiors",
      "New dealer",
      "Production supervisor"
    };
    for (int i = 0; i < phones.length; i++) {
      Dealer d = new Dealer();
      d.setId((long) i + 1);
      d.setDealership(i == 3 ? 3L : (long) i + 1);
      d.setName(names[i]);
      d.setPhone(phones[i]);
      d.setPasswordHash(hash.encode(password));
      d.setRole(roles[i]);
      d.setBalance(new BigDecimal(i == 2 ? "42000" : i == 3 ? "8600" : "0"));
      d.setZone("LOCAL");
      mapper.insert(d);
    }
  }

  public Map<String, Object> profile(long id) {
    Dealer d = mapper.selectById(id);
    if (d == null) throw new BusinessException(40301, "Account unavailable");
    Identity.current().dealership(d.getDealership());
    return view(d);
  }

  private Map<String, Object> view(Dealer d) {
    return Map.of(
        "id",
        d.getId(),
        "dealership",
        d.getDealership(),
        "name",
        d.getName(),
        "phone",
        d.getPhone(),
        "role",
        d.getRole(),
        "balance",
        d.getBalance(),
        "zone",
        d.getZone());
  }

  public Map<String, Object> login(String phone, String password) {
    if (phone == null || password == null)
      throw new BusinessException(40101, "Invalid credentials");
    Dealer d =
        mapper.selectOne(
            new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Dealer>()
                .eq("phone", phone.replace(" ", "")));
    if (d == null || !hash.matches(password, d.getPasswordHash()))
      throw new BusinessException(40101, "Invalid credentials");
    return Map.of(
        "token", Security.token(d.getId(), d.getRole(), d.getDealership()), "profile", view(d));
  }

  public record Money(
      String operationId,
      String orderId,
      long dealerId,
      BigDecimal amount,
      String specificationJson) {}

  @Transactional
  public Map<String, Object> record(Money m) {
    Identity.current().internal();
    Identity.current().dealership(m.dealerId());
    if (m.amount() == null || m.amount().signum() < 0)
      throw new BusinessException(40001, "Invalid deposit");
    var old = db.queryForList("SELECT * FROM deposit_record WHERE operation_id=?", m.operationId());
    if (!old.isEmpty()) return old.get(0);
    if (db.update(
            "UPDATE dealer SET balance=balance-? WHERE id=? AND balance>=?",
            m.amount(),
            m.dealerId(),
            m.amount())
        != 1) throw new BusinessException(40903, "Insufficient deposit balance");
    db.update(
        "INSERT INTO deposit_record(operation_id,order_id,dealer_id,amount,state) VALUES(?,?,?,?, 'RECORDED')",
        m.operationId(),
        m.orderId(),
        m.dealerId(),
        m.amount());
    return Map.of("amount", m.amount(), "state", "RECORDED");
  }

  @Transactional
  public Object refund(String operationId) {
    Identity.current().internal();
    var rows =
        db.queryForList(
            "SELECT * FROM deposit_record WHERE operation_id=? FOR UPDATE", operationId);
    if (rows.isEmpty()) return Map.of("state", "VOID");
    var row = rows.get(0);
    if ("RECORDED".equals(row.get("STATE"))) {
      db.update(
          "UPDATE dealer SET balance=balance+? WHERE id=?",
          row.get("AMOUNT"),
          row.get("DEALER_ID"));
      db.update("UPDATE deposit_record SET state='VOID' WHERE operation_id=?", operationId);
    }
    return Map.of("state", "VOID");
  }

  @Transactional
  public Object invoice(Money m) {
    Identity.current().internal();
    var old = db.queryForList("SELECT * FROM invoice WHERE id=?", m.orderId());
    if (!old.isEmpty()) return old.get(0);
    BigDecimal deposit =
        db.queryForObject(
            "SELECT COALESCE(SUM(amount),0) FROM deposit_record WHERE order_id=? AND state='RECORDED'",
            BigDecimal.class,
            m.orderId());
    db.update(
        "INSERT INTO invoice(id,dealer_id,total,deposit,due,specification_json) VALUES(?,?,?,?,?,?)",
        m.orderId(),
        m.dealerId(),
        m.amount(),
        deposit,
        m.amount().subtract(deposit),
        m.specificationJson());
    db.update(
        "UPDATE deposit_record SET state='APPLIED' WHERE order_id=? AND state='RECORDED'",
        m.orderId());
    return db.queryForMap("SELECT * FROM invoice WHERE id=?", m.orderId());
  }

  @Transactional
  public Object forfeit(String orderId) {
    Identity.current().internal();
    db.update(
        "UPDATE deposit_record SET state='FORFEITED' WHERE order_id=? AND state='RECORDED'",
        orderId);
    return Map.of("state", "FORFEITED");
  }

  public Object invoices(long id) {
    profile(id);
    return db.queryForList(
        "SELECT * FROM invoice WHERE dealer_id=?", mapper.selectById(id).getDealership());
  }

  public Object createUser(Map<String, Object> r) {
    Identity.current().require("OPERATIONS_ADMIN");
    String role = String.valueOf(r.get("role"));
    if (!List.of(
            "DEALER_SALES",
            "DEALER_MANAGER",
            "WORKSHOP_PLANNER",
            "PRODUCTION_SUPERVISOR",
            "OPERATIONS_ADMIN")
        .contains(role)) throw new BusinessException(40001, "Invalid role");
    String phone = String.valueOf(r.get("phone"));
    if (!phone.matches("[0-9]{11}")) throw new BusinessException(40001, "Invalid phone");
    long dealership = Long.parseLong(String.valueOf(r.get("dealership")));
    if (mapper.selectById(dealership) == null)
      throw new BusinessException(40001, "Dealership not found");
    Dealer d = new Dealer();
    d.setId(db.queryForObject("SELECT MAX(id)+1 FROM dealer", Long.class));
    d.setDealership(dealership);
    d.setName(String.valueOf(r.get("name")));
    d.setPhone(phone);
    d.setRole(role);
    d.setBalance(BigDecimal.ZERO);
    d.setZone("LOCAL");
    d.setPasswordHash(hash.encode(System.getenv("FORMAWERK_DEMO_PASSWORD")));
    mapper.insert(d);
    return view(d);
  }

  public Object demoAccounts() {
    if (!Boolean.parseBoolean(System.getenv("FORMAWERK_DEMO_MODE"))) return List.of();
    String password = System.getenv("FORMAWERK_DEMO_PASSWORD");
    if (password == null) return List.of();
    return mapper.selectList(null).stream()
        .filter(d -> hash.matches(password, d.getPasswordHash()))
        .map(
            d ->
                Map.of(
                    "phone",
                    d.getPhone(),
                    "name",
                    d.getName(),
                    "role",
                    d.getRole(),
                    "password",
                    password))
        .toList();
  }

  public Object all() {
    Identity.current().require("OPERATIONS_ADMIN");
    return mapper.selectList(null).stream().map(this::view).toList();
  }
}
