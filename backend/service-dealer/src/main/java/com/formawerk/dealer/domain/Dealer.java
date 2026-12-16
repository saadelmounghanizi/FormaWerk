package com.formawerk.dealer.domain;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("dealer")
public class Dealer {
  @TableId private Long id;
  private Long dealership;
  private String name;
  private String phone;
  private String passwordHash;
  private String role;
  private java.math.BigDecimal balance;
  private String zone;
}
