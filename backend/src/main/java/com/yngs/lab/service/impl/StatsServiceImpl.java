package com.yngs.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yngs.lab.common.CsvUtils;
import com.yngs.lab.common.enums.BorrowStatus;
import com.yngs.lab.common.enums.DeviceStatus;
import com.yngs.lab.common.enums.RepairStatus;
import com.yngs.lab.entity.BorrowRecord;
import com.yngs.lab.entity.Consumable;
import com.yngs.lab.entity.Equipment;
import com.yngs.lab.entity.RepairRecord;
import com.yngs.lab.mapper.BorrowRecordMapper;
import com.yngs.lab.mapper.ConsumableMapper;
import com.yngs.lab.mapper.EquipmentMapper;
import com.yngs.lab.mapper.RepairRecordMapper;
import com.yngs.lab.security.CurrentUser;
import com.yngs.lab.service.OperationLogService;
import com.yngs.lab.service.PermissionHelper;
import com.yngs.lab.service.StatsService;
import com.yngs.lab.service.VoSupport;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 统计与导出实现。导出采用带 BOM 的 CSV（Excel 兼容），
 * 不引入 EasyExcel 等额外依赖，避免版本/API 兼容风险。
 */
@Service
public class StatsServiceImpl implements StatsService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final EquipmentMapper equipmentMapper;
    private final BorrowRecordMapper borrowRecordMapper;
    private final RepairRecordMapper repairRecordMapper;
    private final ConsumableMapper consumableMapper;
    private final PermissionHelper permissionHelper;
    private final OperationLogService operationLogService;
    private final VoSupport voSupport;

    public StatsServiceImpl(EquipmentMapper equipmentMapper, BorrowRecordMapper borrowRecordMapper,
                            RepairRecordMapper repairRecordMapper, ConsumableMapper consumableMapper,
                            PermissionHelper permissionHelper, OperationLogService operationLogService,
                            VoSupport voSupport) {
        this.equipmentMapper = equipmentMapper;
        this.borrowRecordMapper = borrowRecordMapper;
        this.repairRecordMapper = repairRecordMapper;
        this.consumableMapper = consumableMapper;
        this.permissionHelper = permissionHelper;
        this.operationLogService = operationLogService;
        this.voSupport = voSupport;
    }

    @Override
    public Map<String, Object> overview() {
        permissionHelper.requireAdmin();
        List<Equipment> equipments = scopedEquipments();
        List<BorrowRecord> borrows = scopedBorrows(equipments);
        List<RepairRecord> repairs = scopedRepairs(equipments);
        List<Consumable> consumables = scopedConsumables();

        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("equipmentTotal", equipments.size());
        overview.put("borrowTotal", borrows.size());
        overview.put("repairTotal", repairs.size());
        overview.put("consumableTotal", consumables.size());
        overview.put("consumableWarningCount", consumables.stream()
                .filter(c -> c.getStock() != null && c.getWarningThreshold() != null
                        && c.getStock() <= c.getWarningThreshold()).count());
        overview.put("equipmentByStatus", groupByStatus(equipments));
        overview.put("equipmentByCategory", groupByCategory(equipments));
        overview.put("borrowByStatus", groupBorrowByStatus(borrows));
        overview.put("repairByStatus", groupRepairByStatus(repairs));
        return overview;
    }

    @Override
    public byte[] exportEquipmentCsv() {
        permissionHelper.requireAdmin();
        List<Equipment> equipments = scopedEquipments();
        Map<Long, String> labNames = voSupport.labNames(
                equipments.stream().map(Equipment::getLabId).collect(Collectors.toSet()));
        List<List<Object>> rows = new ArrayList<>();
        for (Equipment e : equipments) {
            rows.add(List.of(
                    nullToEmpty(e.getCode()), nullToEmpty(e.getName()),
                    nullToEmpty(e.getCategory()), nullToEmpty(e.getBrand()),
                    nullToEmpty(e.getModel()), nullToEmpty(labNames.get(e.getLabId())),
                    VoSupport.deviceLabel(e.getStatus()),
                    e.getPurchaseDate() != null ? e.getPurchaseDate().toString() : "",
                    e.getOriginalValue() != null ? e.getOriginalValue().toPlainString() : ""));
        }
        operationLogService.log("STATS_EXPORT_EQUIPMENT", "equipment", null,
                "导出设备台账 " + rows.size() + " 条");
        return CsvUtils.toCsvBytes(
                List.of("设备编号", "设备名称", "分类", "品牌", "型号", "所属实验室", "状态", "购置日期", "原值(元)"),
                rows);
    }

    @Override
    public byte[] exportBorrowCsv() {
        permissionHelper.requireAdmin();
        List<Equipment> equipments = scopedEquipments();
        List<BorrowRecord> borrows = scopedBorrows(equipments);
        Map<Long, Equipment> equipmentMap = equipments.stream()
                .collect(Collectors.toMap(Equipment::getId, e -> e, (a, b) -> a));
        Map<Long, String> borrowerNames = voSupport.userNames(
                borrows.stream().map(BorrowRecord::getBorrowerId).collect(Collectors.toSet()));
        List<List<Object>> rows = new ArrayList<>();
        for (BorrowRecord b : borrows) {
            Equipment e = equipmentMap.get(b.getEquipmentId());
            rows.add(List.of(
                    b.getId(),
                    e != null ? nullToEmpty(e.getCode()) : "",
                    e != null ? nullToEmpty(e.getName()) : "",
                    nullToEmpty(borrowerNames.get(b.getBorrowerId())),
                    VoSupport.borrowLabel(b.getStatus()),
                    format(b.getApplyAt()), format(b.getExpectedReturnAt()),
                    format(b.getPickupAt()), format(b.getActualReturnAt()),
                    b.getRenewCount() != null ? b.getRenewCount() : 0,
                    nullToEmpty(b.getPurpose())));
        }
        operationLogService.log("STATS_EXPORT_BORROW", "borrow_record", null,
                "导出借用记录 " + rows.size() + " 条");
        return CsvUtils.toCsvBytes(
                List.of("记录ID", "设备编号", "设备名称", "借用人", "状态", "申请时间",
                        "应还时间", "领用时间", "归还验收时间", "续借次数", "借用用途"),
                rows);
    }

    private List<Equipment> scopedEquipments() {
        CurrentUser user = permissionHelper.current();
        LambdaQueryWrapper<Equipment> wrapper = new LambdaQueryWrapper<Equipment>()
                .orderByAsc(Equipment::getLabId).orderByAsc(Equipment::getId);
        if (user.isLabAdmin()) {
            List<Long> myLabs = permissionHelper.myLabIds();
            if (myLabs.isEmpty()) return List.of();
            wrapper.in(Equipment::getLabId, myLabs);
        }
        return equipmentMapper.selectList(wrapper);
    }

    private List<BorrowRecord> scopedBorrows(List<Equipment> equipments) {
        CurrentUser user = permissionHelper.current();
        LambdaQueryWrapper<BorrowRecord> wrapper = new LambdaQueryWrapper<BorrowRecord>()
                .orderByDesc(BorrowRecord::getApplyAt).orderByDesc(BorrowRecord::getId);
        if (user.isLabAdmin()) {
            if (equipments.isEmpty()) return List.of();
            wrapper.in(BorrowRecord::getEquipmentId,
                    equipments.stream().map(Equipment::getId).toList());
        }
        return borrowRecordMapper.selectList(wrapper);
    }

    private List<RepairRecord> scopedRepairs(List<Equipment> equipments) {
        CurrentUser user = permissionHelper.current();
        LambdaQueryWrapper<RepairRecord> wrapper = new LambdaQueryWrapper<>();
        if (user.isLabAdmin()) {
            if (equipments.isEmpty()) return List.of();
            wrapper.in(RepairRecord::getEquipmentId,
                    equipments.stream().map(Equipment::getId).toList());
        }
        return repairRecordMapper.selectList(wrapper);
    }

    private List<Consumable> scopedConsumables() {
        CurrentUser user = permissionHelper.current();
        LambdaQueryWrapper<Consumable> wrapper = new LambdaQueryWrapper<>();
        if (user.isLabAdmin()) {
            List<Long> myLabs = permissionHelper.myLabIds();
            if (myLabs.isEmpty()) return List.of();
            wrapper.in(Consumable::getLabId, myLabs);
        }
        return consumableMapper.selectList(wrapper);
    }

    private List<Map<String, Object>> groupByStatus(List<Equipment> equipments) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (DeviceStatus status : DeviceStatus.values()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("key", status.name());
            item.put("label", status.getLabel());
            item.put("count", equipments.stream()
                    .filter(e -> status.name().equals(e.getStatus())).count());
            result.add(item);
        }
        return result;
    }

    private List<Map<String, Object>> groupByCategory(List<Equipment> equipments) {
        Map<String, Long> counts = equipments.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getCategory() != null && !e.getCategory().isBlank()
                                ? e.getCategory() : "未分类",
                        Collectors.counting()));
        List<Map<String, Object>> result = new ArrayList<>();
        counts.forEach((category, count) -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("key", category);
            item.put("label", category);
            item.put("count", count);
            result.add(item);
        });
        return result;
    }

    private List<Map<String, Object>> groupBorrowByStatus(List<BorrowRecord> borrows) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (BorrowStatus status : BorrowStatus.values()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("key", status.name());
            item.put("label", status.getLabel());
            item.put("count", borrows.stream()
                    .filter(b -> status.name().equals(b.getStatus())).count());
            result.add(item);
        }
        return result;
    }

    private List<Map<String, Object>> groupRepairByStatus(List<RepairRecord> repairs) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (RepairStatus status : RepairStatus.values()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("key", status.name());
            item.put("label", status.getLabel());
            item.put("count", repairs.stream()
                    .filter(r -> status.name().equals(r.getStatus())).count());
            result.add(item);
        }
        return result;
    }

    private String format(LocalDateTime time) {
        return time != null ? time.format(DATE_TIME_FORMATTER) : "";
    }

    private String nullToEmpty(String value) {
        return value != null ? value : "";
    }
}
