package com.formawerk.catalog.service;

import com.formawerk.catalog.domain.*;
import com.formawerk.catalog.repository.*;
import com.formawerk.common.*;
import java.math.*;
import java.util.*;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class Catalog implements org.springframework.boot.ApplicationRunner {
  @org.springframework.beans.factory.annotation.Autowired
  private org.springframework.core.env.Environment env;

  @org.springframework.beans.factory.annotation.Autowired
  private org.springframework.cache.CacheManager cache;

  @org.springframework.context.event.EventListener(
      org.springframework.cloud.context.environment.EnvironmentChangeEvent.class)
  public void changed() {
    for (String name : cache.getCacheNames()) cache.getCache(name).clear();
  }

  public Template effective(Template t) {
    if (t == null) return null;
    String k = "formawerk.template." + t.getCode() + ".";
    t.setName(env.getProperty(k + "name", t.getName()));
    t.setNameZh(env.getProperty(k + "name-zh", t.getNameZh()));
    t.setLength(env.getProperty(k + "length", BigDecimal.class, t.getLength()));
    t.setWidth(env.getProperty(k + "width", BigDecimal.class, t.getWidth()));
    t.setHeight(env.getProperty(k + "height", BigDecimal.class, t.getHeight()));
    t.setStatus(env.getProperty(k + "status", t.getStatus()));
    t.setBasePrice(rates.base(t.getCode()));
    return t;
  }

  private final TemplateMapper mapper;
  private final JdbcTemplate db;
  private final Rates rates;

  public Catalog(TemplateMapper mapper, JdbcTemplate db, Rates rates) {
    this.mapper = mapper;
    this.db = db;
    this.rates = rates;
  }

  public void run(org.springframework.boot.ApplicationArguments args) {
    String[] codes = {"TABLE", "CABINET", "CHAIR", "DRESSER"},
        names =
            {"Atelier dining table", "Forma storage cabinet", "Arc dining chair", "Linea dresser"},
        zh = {"工坊餐桌", "方木储物柜", "弧线餐椅", "线条斗柜"};
    int[][] sizes = {{180, 90, 75}, {120, 45, 160}, {50, 50, 80}, {120, 45, 80}};
    for (int i = 0; i < 4; i++) {
      Template t = new Template();
      t.setCode(codes[i]);
      t.setName(names[i]);
      t.setNameZh(zh[i]);
      t.setFamily(codes[i]);
      t.setLength(BigDecimal.valueOf(sizes[i][0]));
      t.setWidth(BigDecimal.valueOf(sizes[i][1]));
      t.setHeight(BigDecimal.valueOf(sizes[i][2]));
      t.setBasePrice(rates.base(codes[i]));
      t.setStatus("ACTIVE");
      mapper.insert(t);
      for (String group : List.of("finish", "legs", "upholstery"))
        db.update(
            "INSERT INTO option_group VALUES(?,?,?,true)", codes[i] + "_" + group, codes[i], group);
      String[][] options = {
        {"finish", "oak", "Natural oak", "原色橡木", "BOARD_OAK"},
        {"finish", "walnut", "Walnut", "胡桃木", "BOARD_WALNUT"},
        {"finish", "ivory", "Ivory", "象牙白", "BOARD_IVORY"},
        {"legs", "black", "Black steel", "黑色钢制", "HARDWARE_BLACK"},
        {"legs", "brass", "Brass", "黄铜", "HARDWARE_BRASS"},
        {"upholstery", "none", "No upholstery", "无软包", ""},
        {"upholstery", "linen", "Natural linen", "天然亚麻", "FABRIC_LINEN"}
      };
      for (String[] o : options)
        db.update(
            "INSERT INTO option_item VALUES(?,?,?,?,0,?, '*')",
            codes[i] + "_" + o[1],
            codes[i] + "_" + o[0],
            o[2],
            o[3],
            o[4]);
      db.update(
          "INSERT INTO bom_line(template_code,material_code,quantity,unit,waste_percent) VALUES(?, 'BOARD', ?, 'm2', 8)",
          codes[i],
          i == 2 ? 1 : 4);
    }
  }

  @Cacheable("templates")
  public List<Template> templates() {
    org.slf4j.LoggerFactory.getLogger(Catalog.class).info("CACHE_MISS templates");
    return mapper.selectList(null).stream().map(this::effective).toList();
  }

  @Cacheable("template")
  public Map<String, Object> detail(String code) {
    Template t = effective(mapper.selectById(code));
    if (t == null || !"ACTIVE".equals(t.getStatus()))
      throw new BusinessException(40001, "Unknown or inactive furniture template");
    return Map.of(
        "template",
        t,
        "groups",
        db.queryForList("SELECT * FROM option_group WHERE template_code=?", code),
        "options",
        db.queryForList(
            "SELECT i.* FROM option_item i JOIN option_group g ON g.id=i.group_id WHERE g.template_code=?",
            code));
  }

  @Cacheable(value = "configuration", key = "#s.toString()")
  public Map<String, Object> configure(Spec s) {
    s.validate();
    org.slf4j.LoggerFactory.getLogger(Catalog.class)
        .info("CACHE_MISS configuration {}", s.templateCode());
    Template t = effective(mapper.selectById(s.templateCode()));
    if (t == null) throw new BusinessException(40001, "Unknown furniture template");
    if (s.options().size() != 3
        || !List.of("oak", "walnut", "ivory").contains(s.options().getOrDefault("finish", ""))
        || !List.of("black", "brass").contains(s.options().getOrDefault("legs", ""))
        || !List.of("none", "linen").contains(s.options().getOrDefault("upholstery", "")))
      throw new BusinessException(40001, "Select exactly one finish, leg style and upholstery");
    BigDecimal ratio =
        s.length()
            .multiply(s.width())
            .divide(t.getLength().multiply(t.getWidth()), 6, RoundingMode.CEILING);
    BigDecimal board =
        db.queryForObject(
                "SELECT quantity FROM bom_line WHERE template_code=?",
                BigDecimal.class,
                t.getCode())
            .multiply(ratio)
            .multiply(new BigDecimal("1.08"))
            .setScale(3, RoundingMode.CEILING);
    List<Map<String, Object>> bom = new ArrayList<>();
    bom.add(
        Map.of(
            "materialCode",
            "BOARD_" + s.options().get("finish").toUpperCase(),
            "quantity",
            board,
            "unit",
            "m2",
            "wastePercent",
            8));
    bom.add(
        Map.of(
            "materialCode",
            "HARDWARE_" + s.options().get("legs").toUpperCase(),
            "quantity",
            new BigDecimal("4.320"),
            "unit",
            "pieces",
            "wastePercent",
            8));
    if (s.options().get("upholstery").equals("linen"))
      bom.add(
          Map.of(
              "materialCode",
              "FABRIC_LINEN",
              "quantity",
              new BigDecimal("1.080"),
              "unit",
              "m2",
              "wastePercent",
              8));
    BigDecimal extra =
        s.length()
            .subtract(t.getLength())
            .max(BigDecimal.ZERO)
            .add(s.width().subtract(t.getWidth()).max(BigDecimal.ZERO))
            .add(s.height().subtract(t.getHeight()).max(BigDecimal.ZERO));
    return Map.of(
        "specification",
        s,
        "bom",
        bom,
        "dimensionUnits",
        extra.divide(BigDecimal.TEN, 0, RoundingMode.CEILING));
  }

  public Map<String, Object> quote(Spec s, Map<String, Object> configuration) {
    BigDecimal base = rates.base(s.templateCode()), freight = rates.freight(s.zone());
    if (base.signum() < 0
        || freight.signum() < 0
        || rates.dimension().signum() < 0
        || rates.walnut().signum() < 0
        || rates.brass().signum() < 0
        || rates.linen().signum() < 0)
      throw new BusinessException(40001, "Published pricing is not configured");
    BigDecimal dimensions =
        new BigDecimal(configuration.get("dimensionUnits").toString()).multiply(rates.dimension());
    BigDecimal options =
        s.options().values().stream().map(rates::premium).reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal subtotal = base.add(dimensions).add(options),
        express =
            "EXPRESS".equals(s.serviceLevel())
                ? subtotal.multiply(rates.express()).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO,
        total = subtotal.add(express).add(freight).setScale(2, RoundingMode.HALF_UP);
    int days = "EXPRESS".equals(s.serviceLevel()) ? rates.expressDays() : rates.standardDays();
    var result = new HashMap<String, Object>(configuration);
    result.put("priceType", "DEMO");
    result.put(
        "price",
        Map.of(
            "base",
            base,
            "dimensions",
            dimensions,
            "options",
            options,
            "express",
            express,
            "freight",
            freight,
            "total",
            total));
    result.put("deposit", total.multiply(rates.deposit()).setScale(2, RoundingMode.HALF_UP));
    result.put("depositRatio", rates.deposit());
    result.put("leadDays", days);
    result.put("deliveryDate", s.workDate().plusDays(days));
    result.put("expiresAt", java.time.Instant.now().plusSeconds(86400L * rates.quoteDays()));
    return result;
  }
}
