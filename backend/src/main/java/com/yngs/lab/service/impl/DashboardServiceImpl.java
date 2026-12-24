package com.yngs.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yngs.lab.common.enums.BorrowStatus;
import com.yngs.lab.common.enums.DeviceStatus;
import com.yngs.lab.common.enums.RepairStatus;
import com.yngs.lab.entity.BorrowRecord;
import com.yngs.lab.entity.Consumable;
import com.yngs.lab.entity.Equipment;
import com.yngs.lab.entity.Laboratory;
import com.yngs.lab.entity.RepairRecord;
import com.yngs.lab.mapper.BorrowRecordMapper;
import com.yngs.lab.mapper.ConsumableMapper;
import com.yngs.lab.mapper.EquipmentMapper;
import com.yngs.lab.mapper.LaboratoryMapper;
import com.yngs.lab.mapper.RepairRecordMapper;
import com.yngs.lab.mapper.UserMapper;
import com.yngs.lab.security.CurrentUser;
import com.yngs.lab.service.DashboardService;
import com.yngs.lab.service.PermissionHelper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 仪表盘聚合实现：演示数据量小，采用查询后内存聚合（注释说明）；
 * 数据量大时应改为 SQL GROUP BY 聚合或统计表。
 */
@Service
public class DashboardServiceImpl implements DashboardService {

    private final EquipmentMapper equipmentMapper;
    private final BorrowRecordMapper borrowRecordMapper;
    private final RepairRecordMapper repairRecordMapper;
    private final ConsumableMapper consumableMapper;
    private final LaboratoryMapper laboratoryMapper;
    private final UserMapper userMapper;
    private final PermissionHelper permissionHelper;

    public DashboardServiceImpl(EquipmentMapper equipmentMapper, BorrowRecordMapper borrowRecordMapper,
                                RepairRecordMapper repairRecordMapper, ConsumableMapper consumableMapper,
                                LaboratoryMapper laboratoryMapper, UserMapper userMapper,
                                PermissionHelper permissionHelper) {
        this.equipmentMapper = equipmentMapper;
        this.borrowRecordMapper = borrowRecordMapper;
        this.repairRecordMapper = repairRecordMapper;
        this.consumableMapper = consumableMapper;
        this.laboratoryMapper = laboratoryMapper;
        this.userMapper = userMapper;
        this.permissionHelper = permissionHelper;
    }

    @Override
    public Map<String, Object> stats() {
        CurrentUser user = permissionHelper.current();
        List<Equipment> equipments = scopedEquipments(user);
        List<BorrowRecord> borrows = scopedBorrows(user, equipments);
        LocalDateTime now = LocalDateTime.now();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("equipmentTotal", equipments.size());
        stats.put("availableCount", countDevice(equipments, DeviceStatus.AVAILABLE));
        stats.put("borrowedCount", countDevice(equipments, DeviceStatus.BORROWED));
        stats.put("maintenanceCount", countDevice(equipments, DeviceStatus.MAINTENANCE));
        stats.put("pendingApprovalCount", borrows.stream()
                .filter(b -> BorrowStatus.PENDING_APPROVAL.name().equals(b.getStatus())).count());
        stats.put("overdueCount", borrows.stream()
                .filter(b -> BorrowStatus.OVERDUE.name().equals(b.getStatus())
                        || (BorrowStatus.BORROWED.name().equals(b.getStatus())
                        && b.getExpectedReturnAt() != null && b.getExpectedReturnAt().isBefore(now)))
                .count());
        stats.put("repairPendingCount", scopedRepairPendingCount(user, equipments));
        stats.put("consumableWarningCount", consumableWarningCount(user));
        stats.put("laboratoryTotal", user.isLabAdmin()
                ? permissionHelper.myLabIds().size()
                : laboratoryMapper.selectCount(null));
        stats.put("userTotal", user.isSystemAdmin() ? userMapper.selectCount(null) : 0);
        stats.put("myBorrowingCount", borrowRecordMapper.selectCount(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getBorrowerId, user.id())
                .in(BorrowRecord::getStatus,
                        BorrowStatus.BORROWED.name(), BorrowStatus.OVERDUE.name(),
                        BorrowStatus.RENEW_PENDING.name(), BorrowStatus.RETURN_PENDING.name())));
        return stats;
    }

    @Override
    public Map<String, Object> charts() {
        CurrentUser user = permissionHelper.current();
        List<Equipment> equipments = scopedEquipments(user);
        List<BorrowRecord> borrows = scopedBorrows(user, equipments);

        Map<String, Object> charts = new LinkedHashMap<>();
        charts.put("borrowTrend", borrowTrend(borrows));
        charts.put("deviceStatusDistribution", deviceStatusDistribution(equipments));
        charts.put("labUtilization", labUtilization(user, equipments));
        charts.put("hotEquipment", hotEquipment(equipments, borrows));
        return charts;
    }

    /** 设备范围：借用者看全部（用于可借统计由前端取 availableCount）；实验室管理员仅自己实验室。 */
    private List<Equipment> scopedEquipments(CurrentUser user) {
        LambdaQueryWrapper<Equipment> wrapper = new LambdaQueryWrapper<>();
        if (user.isLabAdmin()) {
            List<Long> myLabs = permissionHelper.myLabIds();
            if (myLabs.isEmpty()) return List.of();
            wrapper.in(Equipment::getLabId, myLabs);
        }
        return equipmentMapper.selectList(wrapper);
    }

    /** 借用范围：借用者仅自己；实验室管理员仅自己实验室设备；系统管理员全部。 */
    private List<BorrowRecord> scopedBorrows(CurrentUser user, List<Equipment> equipments) {
        LambdaQueryWrapper<BorrowRecord> wrapper = new LambdaQueryWrapper<>();
        if (user.isBorrower()) {
            wrapper.eq(BorrowRecord::getBorrowerId, user.id());
        } else if (user.isLabAdmin()) {
            if (equipments.isEmpty()) return List.of();
            wrapper.in(BorrowRecord::getEquipmentId,
                    equipments.stream().map(Equipment::getId).toList());
        }
        return borrowRecordMapper.selectList(wrapper);
    }

    private long countDevice(List<Equipment> equipments, DeviceStatus status) {
        return equipments.stream().filter(e -> status.name().equals(e.getStatus())).count();
    }

    private long scopedRepairPendingCount(CurrentUser user, List<Equipment> equipments) {
        LambdaQueryWrapper<RepairRecord> wrapper = new LambdaQueryWrapper<RepairRecord>()
                .in(RepairRecord::getStatus, RepairStatus.PENDING.name(), RepairStatus.PROCESSING.name());
        if (user.isBorrower()) {
            wrapper.eq(RepairRecord::getReporterId, user.id());
        } else if (user.isLabAdmin()) {
            if (equipments.isEmpty()) return 0;
            wrapper.in(RepairRecord::getEquipmentId,
                    equipments.stream().map(Equipment::getId).toList());
        }
        return repairRecordMapper.selectCount(wrapper);
    }

    private long consumableWarningCount(CurrentUser user) {
        if (user.isBorrower()) return 0;
        LambdaQueryWrapper<Consumable> wrapper = new LambdaQueryWrapper<Consumable>()
                .apply("stock <= warning_threshold");
        if (user.isLabAdmin()) {
            List<Long> myLabs = permissionHelper.myLabIds();
            if (myLabs.isEmpty()) return 0;
            wrapper.in(Consumable::getLabId, myLabs);
        }
        return consumableMapper.selectCount(wrapper);
    }

    private List<Map<String, Object>> borrowTrend(List<BorrowRecord> borrows) {
        LocalDate today = LocalDate.now();
        Map<LocalDate, Long> counts = borrows.stream()
                .filter(b -> b.getApplyAt() != null)
                .collect(Collectors.groupingBy(b -> b.getApplyAt().toLocalDate(), Collectors.counting()));
        List<Map<String, Object>> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", date.toString());
            point.put("count", counts.getOrDefault(date, 0L));
            trend.add(point);
        }
        return trend;
    }

    private List<Map<String, Object>> deviceStatusDistribution(List<Equipment> equipments) {
        List<Map<String, Object>> distribution = new ArrayList<>();
        for (DeviceStatus status : DeviceStatus.values()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("status", status.name());
            item.put("label", status.getLabel());
            item.put("count", countDevice(equipments, status));
            distribution.add(item);
        }
        return distribution;
    }

    private List<Map<String, Object>> labUtilization(CurrentUser user, List<Equipment> equipments) {
        LambdaQueryWrapper<Laboratory> wrapper = new LambdaQueryWrapper<Laboratory>()
                .orderByAsc(Laboratory::getId);
        if (user.isLabAdmin()) {
            List<Long> myLabs = permissionHelper.myLabIds();
            if (myLabs.isEmpty()) return List.of();
            wrapper.in(Laboratory::getId, myLabs);
        }
        Map<Long, List<Equipment>> byLab = equipments.stream()
                .collect(Collectors.groupingBy(Equipment::getLabId));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Laboratory lab : laboratoryMapper.selectList(wrapper)) {
            List<Equipment> labEquipments = byLab.getOrDefault(lab.getId(), List.of());
            long borrowed = labEquipments.stream()
                    .filter(e -> DeviceStatus.BORROWED.name().equals(e.getStatus())).count();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("labId", lab.getId());
            item.put("labName", lab.getName());
            item.put("total", labEquipments.size());
            item.put("borrowed", borrowed);
            item.put("utilizationRate", labEquipments.isEmpty() ? 0
                    : Math.round(borrowed * 1000.0 / labEquipments.size()) / 10.0);
            result.add(item);
        }
        return result;
    }

    private List<Map<String, Object>> hotEquipment(List<Equipment> equipments, List<BorrowRecord> borrows) {
        Map<Long, Equipment> equipmentMap = new HashMap<>();
        for (Equipment e : equipments) equipmentMap.put(e.getId(), e);
        Map<Long, Long> counts = borrows.stream()
                .collect(Collectors.groupingBy(BorrowRecord::getEquipmentId, Collectors.counting()));
        return counts.entrySet().stream()
                .sorted(Map.Entry.<Long, Long>comparingByValue(Comparator.reverseOrder()))
                .limit(5)
                .map(entry -> {
                    Equipment e = equipmentMap.get(entry.getKey());
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("equipmentId", entry.getKey());
                    item.put("equipmentName", e != null ? e.getName() : null);
                    item.put("code", e != null ? e.getCode() : null);
                    item.put("borrowCount", entry.getValue());
                    return item;
                })
                .toList();
    }
}
