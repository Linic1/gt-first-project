package com.yngs.lab.vo;

import java.time.LocalDateTime;

/** 耗材出入库流水视图（type: IN 入库 / OUT 出库）。 */
public record ConsumableFlowVO(Long id, Long consumableId, String consumableName, String type,
                               Integer quantity, Long operatorId, String operatorName,
                               String remark, LocalDateTime createdAt) {
}
