package com.yngs.lab.common;

import com.yngs.lab.common.enums.BorrowStatus;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * 借用状态机纯逻辑（无数据库依赖，便于单元测试）。
 * 状态流转：PENDING_APPROVAL →(审批通过) APPROVED_PENDING_PICKUP →(领用) BORROWED
 * →(归还登记) RETURN_PENDING →(验收) RETURNED；BORROWED 超期 → OVERDUE；
 * BORROWED/OVERDUE →(续借申请) RENEW_PENDING →(审批) BORROWED/OVERDUE；
 * 待审批/待领用可取消 → CANCELLED；待审批可驳回 → REJECTED。
 */
public final class BorrowRules {

    private BorrowRules() { }

    /** 进行中状态：同一用户对同一设备存在进行中记录时禁止重复申请。 */
    private static final Set<String> ACTIVE = Set.of(
            BorrowStatus.PENDING_APPROVAL.name(),
            BorrowStatus.APPROVED_PENDING_PICKUP.name(),
            BorrowStatus.BORROWED.name(),
            BorrowStatus.RENEW_PENDING.name(),
            BorrowStatus.RETURN_PENDING.name(),
            BorrowStatus.OVERDUE.name());

    public static boolean isActive(String status) {
        return status != null && ACTIVE.contains(status);
    }

    public static boolean canCancel(String status) {
        return BorrowStatus.PENDING_APPROVAL.name().equals(status)
                || BorrowStatus.APPROVED_PENDING_PICKUP.name().equals(status);
    }

    public static boolean canRenew(String status, int renewCount, int maxRenewCount) {
        return (BorrowStatus.BORROWED.name().equals(status)
                || BorrowStatus.OVERDUE.name().equals(status))
                && renewCount < maxRenewCount;
    }

    public static boolean canReturnApply(String status) {
        return BorrowStatus.BORROWED.name().equals(status)
                || BorrowStatus.OVERDUE.name().equals(status);
    }

    /** 借出中且已过应还时间即逾期（查询时动态判断 + 定时任务落库双保险）。 */
    public static boolean isOverdue(String status, LocalDateTime expectedReturnAt, LocalDateTime now) {
        return BorrowStatus.BORROWED.name().equals(status)
                && expectedReturnAt != null && expectedReturnAt.isBefore(now);
    }

    /** 续借被驳回后回到借出中还是逾期，取决于原应还时间是否已过。 */
    public static String statusAfterRenewReject(LocalDateTime expectedReturnAt, LocalDateTime now) {
        return expectedReturnAt != null && expectedReturnAt.isBefore(now)
                ? BorrowStatus.OVERDUE.name() : BorrowStatus.BORROWED.name();
    }
}
