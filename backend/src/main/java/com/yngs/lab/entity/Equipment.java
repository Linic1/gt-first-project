package com.yngs.lab.entity;

import com.baomidou.mybatisplus.annotation.TableName;

/** 设备台账（一台实物一条记录，status 见 DeviceStatus）（表 equipment） */
@TableName("equipment")
public class Equipment extends BaseEntity {

    private String code;
    private String name;
    private String category;
    private String brand;
    private String model;
    private Long labId;
    private java.time.LocalDate purchaseDate;
    private java.math.BigDecimal originalValue;
    private String status;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public Long getLabId() { return labId; }
    public void setLabId(Long labId) { this.labId = labId; }
    public java.time.LocalDate getPurchaseDate() { return purchaseDate; }
    public void setPurchaseDate(java.time.LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }
    public java.math.BigDecimal getOriginalValue() { return originalValue; }
    public void setOriginalValue(java.math.BigDecimal originalValue) { this.originalValue = originalValue; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
