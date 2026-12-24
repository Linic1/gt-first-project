package com.yngs.lab.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 耗材新建/编辑请求。新建时 stock 为初始库存（>0 会自动写一条入库流水）；
 * 编辑时忽略 stock，库存只能通过入库/出库接口调整，保证流水完整。
 */
public record ConsumableRequest(
        @NotBlank(message = "耗材名称不能为空") @Size(max = 128, message = "耗材名称不能超过128字") String name,
        @Size(max = 128, message = "规格不能超过128字") String spec,
        @Size(max = 16, message = "单位不能超过16字") String unit,
        @NotNull(message = "所属实验室不能为空") Long labId,
        @Min(value = 0, message = "库存不能为负数") Integer stock,
        @Min(value = 0, message = "预警阈值不能为负数") Integer warningThreshold
) {
}
