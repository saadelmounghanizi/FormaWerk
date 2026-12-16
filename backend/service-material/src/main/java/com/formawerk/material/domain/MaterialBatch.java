package com.formawerk.material.domain;

import com.baomidou.mybatisplus.annotation.*;
import java.math.BigDecimal;
import lombok.Data;

@Data
@TableName("material_batch")
public class MaterialBatch {
  @TableId private String code;
  private String materialCode;
  private String batch;
  private String colourCode;
  private java.time.LocalDate intakeDate;
  private BigDecimal quantity;
  private BigDecimal reserved;
  private String state;
}
