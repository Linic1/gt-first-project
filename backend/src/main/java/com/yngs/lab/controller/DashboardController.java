package com.yngs.lab.controller;

import com.yngs.lab.common.Result;
import com.yngs.lab.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 首页仪表盘：统计卡片与图表数据（结构见 DashboardService 注释）。 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        return Result.ok(dashboardService.stats());
    }

    @GetMapping("/charts")
    public Result<Map<String, Object>> charts() {
        return Result.ok(dashboardService.charts());
    }
}
