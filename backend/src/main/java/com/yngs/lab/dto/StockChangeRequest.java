package com.yngs.lab.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 耗材入库/出库请求：quantity 为正数。 */
public record StockChangeRequest(
        @NotNull(message = "数量不能为空") @Min(value = 1, message = "数量必须大于0") Integer quantity,
        @Size(max = 500, message = "备注不能超过500字") String remark
) {
}
