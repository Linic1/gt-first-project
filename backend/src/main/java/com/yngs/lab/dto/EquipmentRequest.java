package com.yngs.lab.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 设备登记/编辑请求。status 可空（新建默认 AVAILABLE；编辑时仅允许 AVAILABLE/DISABLED/MAINTENANCE 间调整）。 */
public record EquipmentRequest(
        @NotBlank(message = "设备编号不能为空") @Size(max = 64, message = "设备编号不能超过64字") String code,
        @NotBlank(message = "设备名称不能为空") @Size(max = 128, message = "设备名称不能超过128字") String name,
        @Size(max = 64, message = "分类不能超过64字") String category,
        @Size(max = 64, message = "品牌不能超过64字") String brand,
        @Size(max = 64, message = "型号不能超过64字") String model,
        @NotNull(message = "所属实验室不能为空") Long labId,
        LocalDate purchaseDate,
        @DecimalMin(value = "0", message = "原值不能为负数") BigDecimal originalValue,
        @Size(max = 32, message = "状态不正确") String status
) {
}
