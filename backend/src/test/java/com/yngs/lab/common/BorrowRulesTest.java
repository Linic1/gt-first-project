package com.yngs.lab.common;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 借用状态机纯逻辑测试（无数据库依赖）。 */
class BorrowRulesTest {

    @Test
    void activeStatusesBlockDuplicateApply() {
        assertTrue(BorrowRules.isActive("PENDING_APPROVAL"));
        assertTrue(BorrowRules.isActive("BORROWED"));
        assertTrue(BorrowRules.isActive("OVERDUE"));
        assertFalse(BorrowRules.isActive("RETURNED"));
        assertFalse(BorrowRules.isActive("REJECTED"));
        assertFalse(BorrowRules.isActive(null));
    }

    @Test
    void onlyPendingOrPendingPickupCanCancel() {
        assertTrue(BorrowRules.canCancel("PENDING_APPROVAL"));
        assertTrue(BorrowRules.canCancel("APPROVED_PENDING_PICKUP"));
        assertFalse(BorrowRules.canCancel("BORROWED"));
        assertFalse(BorrowRules.canCancel("RETURNED"));
    }

    @Test
    void renewLimitedByStatusAndCount() {
        assertTrue(BorrowRules.canRenew("BORROWED", 0, 2));
        assertTrue(BorrowRules.canRenew("OVERDUE", 1, 2));
        assertFalse(BorrowRules.canRenew("BORROWED", 2, 2));
        assertFalse(BorrowRules.canRenew("PENDING_APPROVAL", 0, 2));
        assertFalse(BorrowRules.canRenew("RENEW_PENDING", 0, 2));
    }

    @Test
    void overdueDetection() {
        LocalDateTime now = LocalDateTime.of(2027, 1, 10, 12, 0);
        assertTrue(BorrowRules.isOverdue("BORROWED", now.minusHours(1), now));
        assertFalse(BorrowRules.isOverdue("BORROWED", now.plusHours(1), now));
        assertFalse(BorrowRules.isOverdue("RETURNED", now.minusHours(1), now));
        assertFalse(BorrowRules.isOverdue("BORROWED", null, now));
    }

    @Test
    void statusAfterRenewRejectDependsOnOriginalDueTime() {
        LocalDateTime now = LocalDateTime.of(2027, 1, 10, 12, 0);
        assertEquals("BORROWED", BorrowRules.statusAfterRenewReject(now.plusDays(1), now));
        assertEquals("OVERDUE", BorrowRules.statusAfterRenewReject(now.minusDays(1), now));
    }
}
