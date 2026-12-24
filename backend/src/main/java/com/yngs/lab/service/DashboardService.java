package com.yngs.lab.service;

import java.util.Map;

/**
 * 首页仪表盘数据（按角色范围聚合：系统管理员全部、实验室管理员自己实验室、
 * 借用者可借设备与自己的借用）。
 */
public interface DashboardService {

    /**
     * 统计卡片，键：equipmentTotal/availableCount/borrowedCount/maintenanceCount/
     * pendingApprovalCount/overdueCount/repairPendingCount/consumableWarningCount/
     * laboratoryTotal/userTotal/myBorrowingCount。
     */
    Map<String, Object> stats();

    /**
     * 图表数据，键：
     * borrowTrend 近7天借用趋势 [{date,count}]；
     * deviceStatusDistribution 设备状态分布 [{status,label,count}]；
     * labUtilization 实验室利用率 [{labId,labName,total,borrowed,utilizationRate}]（rate 为 0-100 百分比）；
     * hotEquipment 热门设备 TOP5 [{equipmentId,equipmentName,code,borrowCount}]。
     */
    Map<String, Object> charts();
}
