package com.yngs.lab.common.enums;

/**
 * 设备状态（与 database/schema.sql 中 equipment.status 取值一致）。
 */
public enum DeviceStatus {
    AVAILABLE("可借"),
    PENDING_PICKUP("待领用"),
    BORROWED("借出"),
    MAINTENANCE("维修中"),
    DISABLED("停用"),
    SCRAPPED("报废");

    private final String label;

    DeviceStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** 维修中、停用、报废的设备不允许新的借用申请通过。 */
    public boolean canBorrow() {
        return this == AVAILABLE;
    }
}
