package com.formawerk.catalog.service;

import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

@Component
@RefreshScope
public class Rates {
  @Value("${formawerk.deposit-ratio:0.30}")
  public BigDecimal deposit;

  @Value("${formawerk.express-surcharge:0.15}")
  public BigDecimal express;

  @Value("${formawerk.standard-days:21}")
  public int standardDays;

  @Value("${formawerk.express-days:14}")
  public int expressDays;

  @Value("${formawerk.quote-days:7}")
  public int quoteDays;

  @Value("${formawerk.dimension-premium:-1}")
  public BigDecimal dimension;

  @Value("${formawerk.base.table:-1}")
  public BigDecimal table;

  @Value("${formawerk.base.cabinet:-1}")
  public BigDecimal cabinet;

  @Value("${formawerk.base.chair:-1}")
  public BigDecimal chair;

  @Value("${formawerk.base.dresser:-1}")
  public BigDecimal dresser;

  @Value("${formawerk.option.walnut:-1}")
  public BigDecimal walnut;

  @Value("${formawerk.option.brass:-1}")
  public BigDecimal brass;

  @Value("${formawerk.option.linen:-1}")
  public BigDecimal linen;

  @Value("${formawerk.freight.local:-1}")
  public BigDecimal local;

  @Value("${formawerk.freight.regional:-1}")
  public BigDecimal regional;

  @Value("${formawerk.freight.national:-1}")
  public BigDecimal national;

  @Value("${formawerk.option.oak:0}")
  public BigDecimal oak;

  @Value("${formawerk.option.ivory:0}")
  public BigDecimal ivory;

  @Value("${formawerk.option.black:0}")
  public BigDecimal black;

  @Value("${formawerk.option.none:0}")
  public BigDecimal none;

  public BigDecimal premium(String code) {
    return switch (code) {
      case "oak" -> oak;
      case "ivory" -> ivory;
      case "walnut" -> walnut;
      case "black" -> black;
      case "brass" -> brass;
      case "none" -> none;
      case "linen" -> linen;
      default -> throw new IllegalArgumentException();
    };
  }

  public java.util.Map<String, Object> values() {
    return java.util.Map.of(
        "depositRatio",
        deposit,
        "expressSurcharge",
        express,
        "standardDays",
        standardDays,
        "expressDays",
        expressDays,
        "quoteDays",
        quoteDays,
        "dimensionPremium",
        dimension);
  }

  public BigDecimal base(String code) {
    return switch (code) {
      case "TABLE" -> table;
      case "CABINET" -> cabinet;
      case "CHAIR" -> chair;
      case "DRESSER" -> dresser;
      default -> throw new IllegalArgumentException();
    };
  }

  public BigDecimal freight(String zone) {
    return switch (zone) {
      case "LOCAL" -> local;
      case "REGIONAL" -> regional;
      case "NATIONAL" -> national;
      default -> throw new com.formawerk.common.BusinessException(40001, "Unknown freight zone");
    };
  }

  public BigDecimal deposit() {
    return deposit;
  }

  public BigDecimal express() {
    return express;
  }

  public int standardDays() {
    return standardDays;
  }

  public int expressDays() {
    return expressDays;
  }

  public int quoteDays() {
    return quoteDays;
  }

  public BigDecimal dimension() {
    return dimension;
  }

  public BigDecimal table() {
    return table;
  }

  public BigDecimal cabinet() {
    return cabinet;
  }

  public BigDecimal chair() {
    return chair;
  }

  public BigDecimal dresser() {
    return dresser;
  }

  public BigDecimal walnut() {
    return walnut;
  }

  public BigDecimal brass() {
    return brass;
  }

  public BigDecimal linen() {
    return linen;
  }

  public BigDecimal local() {
    return local;
  }

  public BigDecimal regional() {
    return regional;
  }

  public BigDecimal national() {
    return national;
  }
}
