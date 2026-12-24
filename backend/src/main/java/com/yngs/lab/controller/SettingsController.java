package com.yngs.lab.controller;

import com.yngs.lab.common.Result;
import com.yngs.lab.service.SettingsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 系统设置接口（内存实现见 SettingsService；修改仅系统管理员）。 */
@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final SettingsService settingsService;

    public SettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    public Result<Map<String, Object>> get() {
        return Result.ok(settingsService.getAll());
    }

    @PutMapping
    public Result<Map<String, Object>> update(@RequestBody Map<String, Object> updates) {
        return Result.ok(settingsService.update(updates));
    }
}
