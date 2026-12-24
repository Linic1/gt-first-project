package com.yngs.lab.vo;

import java.time.LocalDateTime;

/** 实验室视图（含负责管理员姓名与设备数）。 */
public record LaboratoryVO(Long id, String name, String location, Long adminId, String adminName,
                           String description, Integer status, long equipmentCount,
                           LocalDateTime createdAt) {
}
