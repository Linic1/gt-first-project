package com.yngs.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yngs.lab.common.BusinessException;
import com.yngs.lab.common.PageHelper;
import com.yngs.lab.common.enums.DeviceStatus;
import com.yngs.lab.common.enums.RepairStatus;
import com.yngs.lab.common.enums.RoleCode;
import com.yngs.lab.dto.RepairCreateRequest;
import com.yngs.lab.entity.Equipment;
import com.yngs.lab.entity.RepairRecord;
import com.yngs.lab.entity.Role;
import com.yngs.lab.entity.User;
import com.yngs.lab.mapper.EquipmentMapper;
import com.yngs.lab.mapper.RepairRecordMapper;
import com.yngs.lab.mapper.RoleMapper;
import com.yngs.lab.mapper.UserMapper;
import com.yngs.lab.security.CurrentUser;
import com.yngs.lab.service.OperationLogService;
import com.yngs.lab.service.PermissionHelper;
import com.yngs.lab.service.RepairService;
import com.yngs.lab.service.SettingsService;
import com.yngs.lab.service.VoSupport;
import com.yngs.lab.vo.RepairVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** 维修/报废实现：状态变更与设备状态联动均在事务内以条件更新完成。 */
@Service
public class RepairServiceImpl implements RepairService {

    private final RepairRecordMapper repairRecordMapper;
    private final EquipmentMapper equipmentMapper;
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final PermissionHelper permissionHelper;
    private final OperationLogService operationLogService;
    private final SettingsService settingsService;
    private final VoSupport voSupport;

    public RepairServiceImpl(RepairRecordMapper repairRecordMapper, EquipmentMapper equipmentMapper,
                             UserMapper userMapper, RoleMapper roleMapper,
                             PermissionHelper permissionHelper, OperationLogService operationLogService,
                             SettingsService settingsService, VoSupport voSupport) {
        this.repairRecordMapper = repairRecordMapper;
        this.equipmentMapper = equipmentMapper;
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.permissionHelper = permissionHelper;
        this.operationLogService = operationLogService;
        this.settingsService = settingsService;
        this.voSupport = voSupport;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RepairVO create(RepairCreateRequest request) {
        CurrentUser user = permissionHelper.current();
        if (user.isBorrower() && !settingsService.getBoolean("allowBorrowerRepair", true)) {
            throw BusinessException.forbidden("系统已关闭借用者报修，请联系实验室管理员");
        }
        Equipment equipment = requireEquipment(request.equipmentId());
        if (user.isLabAdmin()) {
            permissionHelper.assertManageEquipment(equipment);
        }
        // 借出/待领用设备不能直接报修：损坏应在归还验收时登记并自动生成维修单
        if (DeviceStatus.BORROWED.name().equals(equipment.getStatus())
                || DeviceStatus.PENDING_PICKUP.name().equals(equipment.getStatus())) {
            throw BusinessException.conflict("设备借出/待领用中，不能直接报修；损坏请在归还验收时登记");
        }
        if (DeviceStatus.SCRAPPED.name().equals(equipment.getStatus())) {
            throw BusinessException.conflict("设备已报废，不能报修");
        }
        long activeCount = repairRecordMapper.selectCount(new LambdaQueryWrapper<RepairRecord>()
                .eq(RepairRecord::getEquipmentId, equipment.getId())
                .in(RepairRecord::getStatus,
                        RepairStatus.PENDING.name(),
                        RepairStatus.PROCESSING.name(),
                        RepairStatus.SCRAP_PENDING.name()));
        if (activeCount > 0) {
            throw BusinessException.conflict("该设备已有进行中的维修单");
        }
        RepairRecord repair = new RepairRecord();
        repair.setEquipmentId(equipment.getId());
        repair.setReporterId(user.id());
        repair.setFaultDescription(request.faultDescription().trim());
        repair.setStatus(RepairStatus.PENDING.name());
        repair.setReportedAt(LocalDateTime.now());
        repairRecordMapper.insert(repair);
        if (!DeviceStatus.MAINTENANCE.name().equals(equipment.getStatus())) {
            int rows = equipmentMapper.update(null, new LambdaUpdateWrapper<Equipment>()
                    .eq(Equipment::getId, equipment.getId())
                    .in(Equipment::getStatus,
                            DeviceStatus.AVAILABLE.name(), DeviceStatus.DISABLED.name())
                    .set(Equipment::getStatus, DeviceStatus.MAINTENANCE.name())
                    .setSql("version = version + 1"));
            if (rows == 0) {
                throw BusinessException.conflict("设备状态已变更，报修失败");
            }
        }
        operationLogService.log("REPAIR_CREATE", "repair_record", repair.getId(),
                "报修设备 " + equipment.getCode() + "：" + repair.getFaultDescription());
        return toVO(repair);
    }

    @Override
    public IPage<RepairVO> page(long page, long size, String status, Long equipmentId, String keyword) {
        CurrentUser user = permissionHelper.current();
        LambdaQueryWrapper<RepairRecord> wrapper = new LambdaQueryWrapper<>();
        if (user.isBorrower()) {
            wrapper.eq(RepairRecord::getReporterId, user.id());
        } else if (user.isLabAdmin()) {
            List<Long> equipmentIds = scopedEquipmentIds();
            if (equipmentIds.isEmpty()) return PageHelper.empty(page, size);
            wrapper.in(RepairRecord::getEquipmentId, equipmentIds);
        }
        wrapper.eq(status != null && !status.isBlank(), RepairRecord::getStatus,
                        status != null ? status.trim() : null)
                .eq(equipmentId != null, RepairRecord::getEquipmentId, equipmentId)
                .like(keyword != null && !keyword.isBlank(), RepairRecord::getFaultDescription,
                        keyword != null ? keyword.trim() : null)
                .orderByDesc(RepairRecord::getReportedAt)
                .orderByDesc(RepairRecord::getId);
        Page<RepairRecord> result = repairRecordMapper.selectPage(PageHelper.of(page, size), wrapper);
        return PageHelper.convert(result, voSupport.toRepairVOs(result.getRecords()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RepairVO assign(Long repairId, Long assigneeId) {
        permissionHelper.requireAdmin();
        RepairRecord repair = requireRepair(repairId);
        Equipment equipment = requireEquipment(repair.getEquipmentId());
        permissionHelper.assertManageEquipment(equipment);
        User assignee = userMapper.selectById(assigneeId);
        if (assignee == null || assignee.getStatus() == null || assignee.getStatus() != 1) {
            throw BusinessException.badRequest("维修负责人不存在或已禁用");
        }
        Role role = roleMapper.selectById(assignee.getRoleId());
        if (role == null || RoleCode.BORROWER.name().equals(role.getCode())) {
            throw BusinessException.badRequest("维修负责人必须是管理员角色的用户");
        }
        int rows = repairRecordMapper.update(null, new LambdaUpdateWrapper<RepairRecord>()
                .eq(RepairRecord::getId, repairId)
                .in(RepairRecord::getStatus, RepairStatus.PENDING.name(), RepairStatus.PROCESSING.name())
                .set(RepairRecord::getStatus, RepairStatus.PROCESSING.name())
                .set(RepairRecord::getAssigneeId, assigneeId)
                .setSql("version = version + 1"));
        if (rows == 0) {
            throw BusinessException.conflict("仅待派单/维修中的维修单可以派单");
        }
        operationLogService.log("REPAIR_ASSIGN", "repair_record", repairId,
                "维修派单给 " + assignee.getUsername() + "，设备 " + equipment.getCode());
        return toVO(requireRepair(repairId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RepairVO finish(Long repairId, String result) {
        CurrentUser user = permissionHelper.current();
        RepairRecord repair = requireRepair(repairId);
        Equipment equipment = requireEquipment(repair.getEquipmentId());
        // 管理该实验室的管理员或被派单的负责人可完成维修
        if (!user.id().equals(repair.getAssigneeId())) {
            permissionHelper.assertManageEquipment(equipment);
        }
        int rows = repairRecordMapper.update(null, new LambdaUpdateWrapper<RepairRecord>()
                .eq(RepairRecord::getId, repairId)
                .in(RepairRecord::getStatus, RepairStatus.PENDING.name(), RepairStatus.PROCESSING.name())
                .set(RepairRecord::getStatus, RepairStatus.FINISHED.name())
                .set(RepairRecord::getFinishedAt, LocalDateTime.now())
                .set(RepairRecord::getResult, result != null ? result.trim() : null)
                .setSql("version = version + 1"));
        if (rows == 0) {
            throw BusinessException.conflict("仅待派单/维修中的维修单可以完成");
        }
        // 设备恢复可借（仅当仍处于维修中；已报废等状态不恢复）
        equipmentMapper.update(null, new LambdaUpdateWrapper<Equipment>()
                .eq(Equipment::getId, equipment.getId())
                .eq(Equipment::getStatus, DeviceStatus.MAINTENANCE.name())
                .set(Equipment::getStatus, DeviceStatus.AVAILABLE.name())
                .setSql("version = version + 1"));
        operationLogService.log("REPAIR_FINISH", "repair_record", repairId,
                "维修完成，设备 " + equipment.getCode() + " 恢复可借"
                        + (result != null && !result.isBlank() ? "，结果：" + result.trim() : ""));
        return toVO(requireRepair(repairId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RepairVO scrapApply(Long repairId) {
        permissionHelper.requireAdmin();
        RepairRecord repair = requireRepair(repairId);
        Equipment equipment = requireEquipment(repair.getEquipmentId());
        permissionHelper.assertManageEquipment(equipment);
        int rows = repairRecordMapper.update(null, new LambdaUpdateWrapper<RepairRecord>()
                .eq(RepairRecord::getId, repairId)
                .in(RepairRecord::getStatus, RepairStatus.PENDING.name(), RepairStatus.PROCESSING.name())
                .set(RepairRecord::getStatus, RepairStatus.SCRAP_PENDING.name())
                .setSql("version = version + 1"));
        if (rows == 0) {
            throw BusinessException.conflict("仅待派单/维修中的维修单可以申请报废");
        }
        operationLogService.log("REPAIR_SCRAP_APPLY", "repair_record", repairId,
                "申请报废设备 " + equipment.getCode() + " " + equipment.getName());
        return toVO(requireRepair(repairId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RepairVO scrapApprove(Long repairId) {
        permissionHelper.requireSystemAdmin();
        RepairRecord repair = requireRepair(repairId);
        Equipment equipment = requireEquipment(repair.getEquipmentId());
        int rows = repairRecordMapper.update(null, new LambdaUpdateWrapper<RepairRecord>()
                .eq(RepairRecord::getId, repairId)
                .eq(RepairRecord::getStatus, RepairStatus.SCRAP_PENDING.name())
                .set(RepairRecord::getStatus, RepairStatus.SCRAPPED.name())
                .set(RepairRecord::getFinishedAt, LocalDateTime.now())
                .setSql("version = version + 1"));
        if (rows == 0) {
            throw BusinessException.conflict("仅报废待审批的维修单可以审批通过");
        }
        equipmentMapper.update(null, new LambdaUpdateWrapper<Equipment>()
                .eq(Equipment::getId, equipment.getId())
                .ne(Equipment::getStatus, DeviceStatus.SCRAPPED.name())
                .set(Equipment::getStatus, DeviceStatus.SCRAPPED.name())
                .setSql("version = version + 1"));
        operationLogService.log("REPAIR_SCRAP_APPROVE", "repair_record", repairId,
                "报废审批通过，设备 " + equipment.getCode() + " " + equipment.getName());
        return toVO(requireRepair(repairId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RepairVO scrapReject(Long repairId) {
        permissionHelper.requireSystemAdmin();
        RepairRecord repair = requireRepair(repairId);
        int rows = repairRecordMapper.update(null, new LambdaUpdateWrapper<RepairRecord>()
                .eq(RepairRecord::getId, repairId)
                .eq(RepairRecord::getStatus, RepairStatus.SCRAP_PENDING.name())
                .set(RepairRecord::getStatus, RepairStatus.PROCESSING.name())
                .setSql("version = version + 1"));
        if (rows == 0) {
            throw BusinessException.conflict("仅报废待审批的维修单可以驳回");
        }
        operationLogService.log("REPAIR_SCRAP_REJECT", "repair_record", repairId, "报废申请被驳回，回到维修中");
        return toVO(requireRepair(repairId));
    }

    private List<Long> scopedEquipmentIds() {
        List<Long> labIds = permissionHelper.myLabIds();
        if (labIds.isEmpty()) return List.of();
        return equipmentMapper.selectList(new LambdaQueryWrapper<Equipment>()
                        .in(Equipment::getLabId, labIds).select(Equipment::getId))
                .stream().map(Equipment::getId).toList();
    }

    private RepairRecord requireRepair(Long id) {
        RepairRecord repair = repairRecordMapper.selectById(id);
        if (repair == null) throw BusinessException.notFound("维修记录不存在");
        return repair;
    }

    private Equipment requireEquipment(Long id) {
        Equipment equipment = equipmentMapper.selectById(id);
        if (equipment == null) throw BusinessException.notFound("设备不存在");
        return equipment;
    }

    private RepairVO toVO(RepairRecord repair) {
        return voSupport.toRepairVOs(List.of(repair)).get(0);
    }
}
