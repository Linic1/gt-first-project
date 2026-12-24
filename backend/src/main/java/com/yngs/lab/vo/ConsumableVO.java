package com.yngs.lab.vo;

import java.time.LocalDateTime;

/** 耗材视图（warning=true 表示库存已达预警阈值）。 */
public record ConsumableVO(Long id, String name, String spec, String unit, Long labId, String labName,
                           Integer stock, Integer warningThreshold, boolean warning,
                           LocalDateTime createdAt, LocalDateTime updatedAt) {
}
