package com.yngs.lab.common.enums;

/**
 * 借用申请状态（与设备状态分开维护，通过业务规则联动）。
 */
public enum BorrowStatus {
    PENDING_APPROVAL("待审批"),
    REJECTED("已驳回"),
    APPROVED_PENDING_PICKUP("已通过待领用"),
    BORROWED("借出中"),
    RENEW_PENDING("续借待审批"),
    RETURN_PENDING("归还待验收"),
    RETURNED("已归还"),
    OVERDUE("已逾期"),
    CANCELLED("已取消");

    private final String label;

    BorrowStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
