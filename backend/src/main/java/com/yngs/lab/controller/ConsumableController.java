package com.yngs.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yngs.lab.common.Result;
import com.yngs.lab.dto.ConsumableRequest;
import com.yngs.lab.dto.StockChangeRequest;
import com.yngs.lab.service.ConsumableService;
import com.yngs.lab.vo.ConsumableFlowVO;
import com.yngs.lab.vo.ConsumableVO;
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

import java.util.List;

/** 耗材接口：台账/出入库/流水/预警。 */
@RestController
@RequestMapping("/api/consumables")
public class ConsumableController {

    private final ConsumableService consumableService;

    public ConsumableController(ConsumableService consumableService) {
        this.consumableService = consumableService;
    }

    @GetMapping
    public Result<IPage<ConsumableVO>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long labId) {
        return Result.ok(consumableService.page(page, size, keyword, labId));
    }

    @PostMapping
    public Result<ConsumableVO> create(@Valid @RequestBody ConsumableRequest request) {
        return Result.ok(consumableService.create(request));
    }

    @PutMapping("/{id}")
    public Result<ConsumableVO> update(@PathVariable Long id, @Valid @RequestBody ConsumableRequest request) {
        return Result.ok(consumableService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        consumableService.delete(id);
        return Result.ok();
    }

    @PostMapping("/{id}/in")
    public Result<ConsumableVO> stockIn(@PathVariable Long id, @Valid @RequestBody StockChangeRequest request) {
        return Result.ok(consumableService.stockIn(id, request));
    }

    @PostMapping("/{id}/out")
    public Result<ConsumableVO> stockOut(@PathVariable Long id, @Valid @RequestBody StockChangeRequest request) {
        return Result.ok(consumableService.stockOut(id, request));
    }

    @GetMapping("/flows")
    public Result<IPage<ConsumableFlowVO>> flows(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long consumableId,
            @RequestParam(required = false) String type) {
        return Result.ok(consumableService.flows(page, size, consumableId, type));
    }

    @GetMapping("/warnings")
    public Result<List<ConsumableVO>> warnings() {
        return Result.ok(consumableService.warnings());
    }
}
