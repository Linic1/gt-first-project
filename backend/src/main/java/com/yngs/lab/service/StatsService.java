package com.yngs.lab.service;

import java.util.Map;

/** 统计报表与导出（管理员；实验室管理员仅自己实验室范围）。 */
public interface StatsService {

    /**
     * 统计概览，键：equipmentTotal/borrowTotal/repairTotal/consumableTotal/
     * consumableWarningCount/equipmentByStatus/equipmentByCategory/borrowByStatus/repairByStatus。
     * 分组值为 [{key,label,count}] 列表。
     */
    Map<String, Object> overview();

    /** 设备台账 CSV（UTF-8 BOM，Excel 可直接打开）。 */
    byte[] exportEquipmentCsv();

    /** 借用记录 CSV（UTF-8 BOM）。 */
    byte[] exportBorrowCsv();
}
