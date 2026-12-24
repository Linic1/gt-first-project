package com.yngs.lab.common.enums;

/** 维修/报废状态（与 repair_record.status 取值一致）。 */
public enum RepairStatus {
    PENDING("待派单"),
    PROCESSING("维修中"),
    FINISHED("已完成"),
    SCRAP_PENDING("报废待审批"),
    SCRAPPED("已报废");

    private final String label;
    RepairStatus(String label) { this.label = label; }
    public String getLabel() { return label; }

    public static String labelOf(String name) {
        if (name == null) return null;
        try { return valueOf(name).label; } catch (IllegalArgumentException e) { return name; }
    }
}
