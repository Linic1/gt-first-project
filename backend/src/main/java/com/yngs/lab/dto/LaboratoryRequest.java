package com.yngs.lab.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 实验室新建/编辑请求。adminId 为负责的实验室管理员用户ID，可空。status: 1启用 0停用。 */
public record LaboratoryRequest(
        @NotBlank(message = "实验室名称不能为空") @Size(max = 128, message = "实验室名称不能超过128字") String name,
        @Size(max = 255, message = "位置不能超过255字") String location,
        Long adminId,
        @Size(max = 500, message = "描述不能超过500字") String description,
        Integer status
) {
}
