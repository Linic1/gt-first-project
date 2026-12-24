package com.yngs.lab.common.enums;

/**
 * 三类角色：系统管理员、实验室管理员、学生借用者（教师归入借用者）。
 */
public enum RoleCode {
    SYSTEM_ADMIN("系统管理员"),
    LAB_ADMIN("实验室管理员"),
    BORROWER("学生借用者");

    private final String label;

    RoleCode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
