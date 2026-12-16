package com.formawerk.catalog.service;

import com.alibaba.nacos.api.NacosFactory;
import com.alibaba.nacos.api.config.ConfigService;
import com.formawerk.common.*;
import java.io.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class ConfigurationAdmin {
  private final ConfigService nacos;

  public ConfigurationAdmin() throws Exception {
    Properties p = new Properties();
    p.setProperty("serverAddr", "127.0.0.1:8848");
    nacos = NacosFactory.createConfigService(p);
  }

  public Map<String, String> read() {
    try {
      Properties p = new Properties();
      String s = nacos.getConfig("formawerk.properties", "DEFAULT_GROUP", 2000);
      if (s != null) p.load(new StringReader(s));
      Map<String, String> result = new TreeMap<>();
      for (String k : p.stringPropertyNames())
        if (k.startsWith("formawerk.") && !k.contains("secret") && !k.contains("key"))
          result.put(k, p.getProperty(k));
      return result;
    } catch (Exception e) {
      throw new BusinessException(50301, "Configuration centre unavailable");
    }
  }

  public Object update(Map<String, String> values) {
    Identity.current().require("OPERATIONS_ADMIN");
    Map<String, String> old = read();
    for (var e : values.entrySet()) {
      String k = e.getKey();
      if (k.startsWith("formawerk.template.") && old.containsKey(k)) {
        String v = e.getValue();
        if (v == null || v.isBlank() || v.length() > 120)
          throw new BusinessException(40001, "Invalid template value");
        if (k.endsWith("length") || k.endsWith("width") || k.endsWith("height")) {
          BigDecimal n = new BigDecimal(v);
          if (n.signum() <= 0 || n.compareTo(new BigDecimal("500")) > 0)
            throw new BusinessException(40001, "Invalid dimensions");
        }
        if (k.endsWith("status") && !List.of("ACTIVE", "INACTIVE").contains(v))
          throw new BusinessException(40001, "Invalid status");
        old.put(k, v);
        continue;
      }
      if (!old.containsKey(k)
          || !(k.startsWith("formawerk.base.")
              || k.startsWith("formawerk.option.")
              || k.startsWith("formawerk.freight.")
              || k.equals("formawerk.dimension-premium")
              || k.equals("formawerk.deposit-ratio")
              || k.equals("formawerk.express-surcharge")))
        throw new BusinessException(40001, "Unsupported configuration key");
      BigDecimal n = new BigDecimal(e.getValue());
      if (n.signum() < 0
          || n.compareTo(new BigDecimal("1000000")) > 0
          || ((k.endsWith("ratio") || k.endsWith("surcharge")) && n.compareTo(BigDecimal.ONE) > 0))
        throw new BusinessException(40001, "Rate outside permitted range");
      old.put(k, e.getValue());
    }
    try {
      Properties p = new Properties();
      p.putAll(old);
      StringWriter w = new StringWriter();
      p.store(w, "DEMO values only - not commercial prices");
      if (!nacos.publishConfig("formawerk.properties", "DEFAULT_GROUP", w.toString(), "properties"))
        throw new IllegalStateException();
      return Map.of("published", true, "priceType", "DEMO");
    } catch (Exception e) {
      throw new BusinessException(50301, "Could not publish configuration");
    }
  }
}
