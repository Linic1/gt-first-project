package com.yngs.lab.entity;

import com.baomidou.mybatisplus.annotation.TableName;

/** 耗材（stock 低于 warningThreshold 触发库存预警）（表 consumable） */
@TableName("consumable")
public class Consumable extends BaseEntity {

    private String name;
    private String spec;
    private String unit;
    private Long labId;
    private Integer stock;
    private Integer warningThreshold;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSpec() { return spec; }
    public void setSpec(String spec) { this.spec = spec; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public Long getLabId() { return labId; }
    public void setLabId(Long labId) { this.labId = labId; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
    public Integer getWarningThreshold() { return warningThreshold; }
    public void setWarningThreshold(Integer warningThreshold) { this.warningThreshold = warningThreshold; }
}
