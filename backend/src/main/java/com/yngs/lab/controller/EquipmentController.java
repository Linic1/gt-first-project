package com.yngs.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yngs.lab.common.Result;
import com.yngs.lab.dto.EquipmentRequest;
import com.yngs.lab.service.EquipmentService;
import com.yngs.lab.vo.EquipmentVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 设备台账接口。 */
@RestController
@RequestMapping("/api/equipment")
public class EquipmentController {

    private final EquipmentService equipmentService;

    public EquipmentController(EquipmentService equipmentService) {
        this.equipmentService = equipmentService;
    }

    @GetMapping
    public Result<IPage<EquipmentVO>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long labId,
            @RequestParam(required = false) String category) {
        return Result.ok(equipmentService.page(page, size, keyword, status, labId, category));
    }

    @GetMapping("/{id}")
    public Result<EquipmentVO> getById(@PathVariable Long id) {
        return Result.ok(equipmentService.getById(id));
    }

    @PostMapping
    public Result<EquipmentVO> create(@Valid @RequestBody EquipmentRequest request) {
        return Result.ok(equipmentService.create(request));
    }

    @PutMapping("/{id}")
    public Result<EquipmentVO> update(@PathVariable Long id, @Valid @RequestBody EquipmentRequest request) {
        return Result.ok(equipmentService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        equipmentService.delete(id);
        return Result.ok();
    }
}
