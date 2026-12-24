package com.yngs.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yngs.lab.common.Result;
import com.yngs.lab.dto.RepairAssignRequest;
import com.yngs.lab.dto.RepairCreateRequest;
import com.yngs.lab.dto.RepairFinishRequest;
import com.yngs.lab.service.RepairService;
import com.yngs.lab.vo.RepairVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 维修/报废接口。 */
@RestController
@RequestMapping("/api/repair")
public class RepairController {

    private final RepairService repairService;

    public RepairController(RepairService repairService) {
        this.repairService = repairService;
    }

    @PostMapping
    public Result<RepairVO> create(@Valid @RequestBody RepairCreateRequest request) {
        return Result.ok(repairService.create(request));
    }

    @GetMapping("/page")
    public Result<IPage<RepairVO>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long equipmentId,
            @RequestParam(required = false) String keyword) {
        return Result.ok(repairService.page(page, size, status, equipmentId, keyword));
    }

    @PutMapping("/{id}/assign")
    public Result<RepairVO> assign(@PathVariable Long id, @Valid @RequestBody RepairAssignRequest request) {
        return Result.ok(repairService.assign(id, request.assigneeId()));
    }

    @PutMapping("/{id}/finish")
    public Result<RepairVO> finish(@PathVariable Long id,
                                   @Valid @RequestBody(required = false) RepairFinishRequest request) {
        return Result.ok(repairService.finish(id, request != null ? request.result() : null));
    }

    @PutMapping("/{id}/scrap-apply")
    public Result<RepairVO> scrapApply(@PathVariable Long id) {
        return Result.ok(repairService.scrapApply(id));
    }

    @PutMapping("/{id}/scrap-approve")
    public Result<RepairVO> scrapApprove(@PathVariable Long id) {
        return Result.ok(repairService.scrapApprove(id));
    }

    @PutMapping("/{id}/scrap-reject")
    public Result<RepairVO> scrapReject(@PathVariable Long id) {
        return Result.ok(repairService.scrapReject(id));
    }
}
