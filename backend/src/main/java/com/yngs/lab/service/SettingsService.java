package com.yngs.lab.service;

import com.yngs.lab.common.BusinessException;
import com.yngs.lab.security.CurrentUser;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 系统设置：内存 ConcurrentHashMap + 默认值实现（单机演示）。
 * 说明：重启后恢复默认；持久化留待扩展（可新增 sys_setting 表后替换本类存储层，
 * 接口不变）。切勿复用 announcement 等业务表存设置。
 * 已知键：systemName 系统名称、maxBorrowDays 最长借用天数、maxRenewCount 最大续借次数、
 * overdueReminderEnabled 逾期提醒开关、allowBorrowerRepair 是否允许借用者报修。
 */
@Service
public class SettingsService {

    private final ConcurrentHashMap<String, Object> settings = new ConcurrentHashMap<>();
    private final PermissionHelper permissionHelper;
    private final OperationLogService operationLogService;

    public SettingsService(PermissionHelper permissionHelper, OperationLogService operationLogService) {
        this.permissionHelper = permissionHelper;
        this.operationLogService = operationLogService;
        settings.put("systemName", "实验室设备管理系统");
        settings.put("maxBorrowDays", 30);
        settings.put("maxRenewCount", 2);
        settings.put("overdueReminderEnabled", true);
        settings.put("allowBorrowerRepair", true);
    }

    public Map<String, Object> getAll() {
        return new TreeMap<>(settings);
    }

    /** 仅系统管理员可修改；只接受已知键并校验类型，避免脏数据。 */
    public Map<String, Object> update(Map<String, Object> updates) {
        CurrentUser user = permissionHelper.current();
        permissionHelper.requireSystemAdmin();
        if (updates == null || updates.isEmpty()) {
            throw BusinessException.badRequest("设置内容不能为空");
        }
        Map<String, Object> applied = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : updates.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (!settings.containsKey(key)) {
                throw BusinessException.badRequest("未知设置项：" + key);
            }
            Object normalized = normalize(key, value);
            settings.put(key, normalized);
            applied.put(key, normalized);
        }
        operationLogService.log("SETTINGS_UPDATE", "settings", null,
                "修改系统设置：" + applied + "（操作人 " + user.username() + "）");
        return getAll();
    }

    private Object normalize(String key, Object value) {
        Object current = settings.get(key);
        if (current instanceof Integer) {
            if (!(value instanceof Number number)) {
                throw BusinessException.badRequest("设置项 " + key + " 必须为整数");
            }
            int intValue = number.intValue();
            if (intValue < 0 || intValue > 3650) {
                throw BusinessException.badRequest("设置项 " + key + " 取值不合理");
            }
            return intValue;
        }
        if (current instanceof Boolean) {
            if (!(value instanceof Boolean)) {
                throw BusinessException.badRequest("设置项 " + key + " 必须为布尔值");
            }
            return value;
        }
        if (value == null || String.valueOf(value).isBlank()) {
            throw BusinessException.badRequest("设置项 " + key + " 不能为空");
        }
        return String.valueOf(value);
    }

    public int getInt(String key, int defaultValue) {
        Object value = settings.get(key);
        return value instanceof Number number ? number.intValue() : defaultValue;
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        Object value = settings.get(key);
        return value instanceof Boolean bool ? bool : defaultValue;
    }
}
