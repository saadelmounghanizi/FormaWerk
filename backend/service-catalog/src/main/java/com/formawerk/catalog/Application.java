package com.formawerk.catalog;

import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.*;
import org.springframework.context.annotation.*;

@SpringBootApplication(scanBasePackages = {"com.formawerk.catalog", "com.formawerk.common"})
@org.springframework.cache.annotation.EnableCaching
public class Application {
  public static void main(String[] args) {
    SpringApplication.run(Application.class, args);
  }
}
