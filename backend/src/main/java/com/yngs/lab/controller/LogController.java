package com.yngs.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yngs.lab.common.Result;
import com.yngs.lab.service.LogService;
import com.yngs.lab.vo.OperationLogVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 操作日志接口（仅系统管理员）。 */
@RestController
@RequestMapping("/api/logs")
public class LogController {

    private final LogService logService;

    public LogController(LogService logService) {
        this.logService = logService;
    }

    @GetMapping("/page")
    public Result<IPage<OperationLogVO>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) Long operatorId,
            @RequestParam(required = false) String keyword) {
        return Result.ok(logService.page(page, size, action, operatorId, keyword));
    }
}
