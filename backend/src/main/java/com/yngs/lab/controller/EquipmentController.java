package com.yngs.lab.controller;

import com.yngs.lab.common.Result;
import com.yngs.lab.entity.Equipment;
import com.yngs.lab.service.EquipmentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 设备台账接口（骨架）。完整接口清单见 docs/接口清单.md。
 */
@RestController
@RequestMapping("/api/equipments")
public class EquipmentController {

    private final EquipmentService equipmentService;

    public EquipmentController(EquipmentService equipmentService) {
        this.equipmentService = equipmentService;
    }

    /** 借用者浏览：仅返回当前状态为「可借」的设备。 */
    @GetMapping("/available")
    public Result<List<Equipment>> listAvailable() {
        return Result.ok(equipmentService.listAvailable());
    }

    // TODO: 设备登记/编辑/盘点/停用/报废申请（实验室管理员、系统管理员）
}
