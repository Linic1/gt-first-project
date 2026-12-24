package com.yngs.lab.vo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 设备视图（含实验室名称与状态中文标签）。 */
public record EquipmentVO(Long id, String code, String name, String category, String brand, String model,
                          Long labId, String labName, LocalDate purchaseDate, BigDecimal originalValue,
                          String status, String statusLabel, LocalDateTime createdAt, LocalDateTime updatedAt) {
}
