package com.formawerk.catalog.domain;

import com.baomidou.mybatisplus.annotation.*;
import java.math.BigDecimal;
import lombok.Data;

@Data
@TableName("template")
public class Template {
  @TableId private String code;
  private String name;
  private String nameZh;
  private String family;
  private BigDecimal length;
  private BigDecimal width;
  private BigDecimal height;
  private BigDecimal basePrice;
  private String status;
}
