package com.yngs.lab.service;

import com.yngs.lab.common.BusinessException;
import com.yngs.lab.security.CurrentUser;
import com.yngs.lab.security.UserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 系统设置测试：默认值、系统管理员可改、借用者无权、未知键拒绝。
 * PermissionHelper/OperationLogService 传 null 依赖并重写相关方法隔离数据库。
 */
class SettingsServiceTest {

    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    private SettingsService newService() {
        PermissionHelper permissionHelper = new PermissionHelper(null) {
            @Override
            public void requireSystemAdmin() {
                if (!current().isSystemAdmin()) {
                    throw BusinessException.forbidden("仅系统管理员可执行此操作");
                }
            }
        };
        OperationLogService logService = new OperationLogService(null) {
            @Override
            public void log(String action, String targetType, Long targetId, String detail) {
                // 测试中不落库
            }
        };
        return new SettingsService(permissionHelper, logService);
    }

    @Test
    void defaultsPresent() {
        SettingsService service = newService();
        assertEquals(2, service.getInt("maxRenewCount", 0));
        assertEquals(30, service.getInt("maxBorrowDays", 0));
        assertTrue(service.getBoolean("allowBorrowerRepair", false));
    }

    @Test
    void systemAdminCanUpdate() {
        UserContext.set(new CurrentUser(1L, "admin", "管理员", "SYSTEM_ADMIN", "系统管理员"));
        SettingsService service = newService();
        Map<String, Object> result = service.update(Map.of("maxRenewCount", 3));
        assertEquals(3, result.get("maxRenewCount"));
        assertEquals(3, service.getInt("maxRenewCount", 0));
    }

    @Test
    void borrowerCannotUpdate() {
        UserContext.set(new CurrentUser(2L, "stu", "学生", "BORROWER", "学生借用者"));
        SettingsService service = newService();
        assertThrows(BusinessException.class, () -> service.update(Map.of("maxRenewCount", 3)));
    }

    @Test
    void unknownKeyRejected() {
        UserContext.set(new CurrentUser(1L, "admin", "管理员", "SYSTEM_ADMIN", "系统管理员"));
        SettingsService service = newService();
        assertThrows(BusinessException.class, () -> service.update(Map.of("unknownKey", 1)));
    }
}
