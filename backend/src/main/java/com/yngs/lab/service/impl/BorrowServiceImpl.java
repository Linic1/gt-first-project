package com.yngs.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yngs.lab.common.BorrowRules;
import com.yngs.lab.common.BusinessException;
import com.yngs.lab.common.PageHelper;
import com.yngs.lab.common.enums.BorrowStatus;
import com.yngs.lab.common.enums.DeviceStatus;
import com.yngs.lab.common.enums.RepairStatus;
import com.yngs.lab.dto.BorrowApplyRequest;
import com.yngs.lab.entity.BorrowRecord;
import com.yngs.lab.entity.Equipment;
import com.yngs.lab.entity.RepairRecord;
import com.yngs.lab.entity.User;
import com.yngs.lab.mapper.BorrowRecordMapper;
import com.yngs.lab.mapper.EquipmentMapper;
import com.yngs.lab.mapper.RepairRecordMapper;
import com.yngs.lab.mapper.UserMapper;
import com.yngs.lab.security.CurrentUser;
import com.yngs.lab.service.BorrowService;
import com.yngs.lab.service.OperationLogService;
import com.yngs.lab.service.PermissionHelper;
import com.yngs.lab.service.SettingsService;
import com.yngs.lab.service.VoSupport;
import com.yngs.lab.vo.BorrowVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 借用状态机实现。
 * 并发控制：关键状态变更一律用「状态条件更新 + version 自增」的 LambdaUpdateWrapper，
 * 更新行数为 0 说明状态已被他人改变，抛 409 并回滚事务，防止同一设备被两次审批通过、
 * 重复领用/归还。所有多表变更均在同一数据库事务内完成。
 */
@Service
public class BorrowServiceImpl implements BorrowService {

    private final BorrowRecordMapper borrowRecordMapper;
    private final EquipmentMapper equipmentMapper;
    private final RepairRecordMapper repairRecordMapper;
    private final UserMapper userMapper;
    private final PermissionHelper permissionHelper;
    private final OperationLogService operationLogService;
    private final SettingsService settingsService;
    private final VoSupport voSupport;

    public BorrowServiceImpl(BorrowRecordMapper borrowRecordMapper, EquipmentMapper equipmentMapper,
                             RepairRecordMapper repairRecordMapper, UserMapper userMapper,
                             PermissionHelper permissionHelper, OperationLogService operationLogService,
                             SettingsService settingsService, VoSupport voSupport) {
        this.borrowRecordMapper = borrowRecordMapper;
        this.equipmentMapper = equipmentMapper;
        this.repairRecordMapper = repairRecordMapper;
        this.userMapper = userMapper;
        this.permissionHelper = permissionHelper;
        this.operationLogService = operationLogService;
        this.settingsService = settingsService;
        this.voSupport = voSupport;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BorrowVO apply(BorrowApplyRequest request) {
        CurrentUser user = permissionHelper.current();
        LocalDateTime now = LocalDateTime.now();
        if (!request.expectedReturnAt().isAfter(now)) {
            throw BusinessException.badRequest("预计归还时间必须晚于当前时间");
        }
        int maxBorrowDays = settingsService.getInt("maxBorrowDays", 30);
        if (request.expectedReturnAt().isAfter(now.plusDays(maxBorrowDays))) {
            throw BusinessException.badRequest("借用时长不能超过 " + maxBorrowDays + " 天");
        }
        Equipment equipment = requireEquipment(request.equipmentId());
        if (!DeviceStatus.AVAILABLE.name().equals(equipment.getStatus())) {
            throw BusinessException.conflict("设备当前不可借（状态：" + equipment.getStatus() + "）");
        }
        // 同一用户对同一设备已有进行中申请时拦截（待审批不占设备，但不允许重复排队）
        long activeCount = borrowRecordMapper.selectCount(new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getBorrowerId, user.id())
                .eq(BorrowRecord::getEquipmentId, equipment.getId())
                .in(BorrowRecord::getStatus,
                        BorrowStatus.PENDING_APPROVAL.name(),
                        BorrowStatus.APPROVED_PENDING_PICKUP.name(),
                        BorrowStatus.BORROWED.name(),
                        BorrowStatus.RENEW_PENDING.name(),
                        BorrowStatus.RETURN_PENDING.name(),
                        BorrowStatus.OVERDUE.name()));
        if (activeCount > 0) {
            throw BusinessException.conflict("您对该设备已有进行中的借用记录，不能重复申请");
        }
        BorrowRecord record = new BorrowRecord();
        record.setEquipmentId(equipment.getId());
        record.setBorrowerId(user.id());
        record.setStatus(BorrowStatus.PENDING_APPROVAL.name());
        record.setApplyAt(now);
        record.setExpectedReturnAt(request.expectedReturnAt());
        record.setRenewCount(0);
        record.setPurpose(request.purpose());
        borrowRecordMapper.insert(record);
        operationLogService.log("BORROW_APPLY", "borrow_record", record.getId(),
                "申请借用设备 " + equipment.getCode() + " " + equipment.getName()
                        + "，应还 " + request.expectedReturnAt());
        return toVO(record);
    }

    @Override
    public IPage<BorrowVO> myPage(long page, long size, String status) {
        CurrentUser user = permissionHelper.current();
        markOverdue();
        LambdaQueryWrapper<BorrowRecord> wrapper = new LambdaQueryWrapper<BorrowRecord>()
                .eq(BorrowRecord::getBorrowerId, user.id())
                .eq(status != null && !status.isBlank(), BorrowRecord::getStatus,
                        status != null ? status.trim() : null)
                .orderByDesc(BorrowRecord::getApplyAt)
                .orderByDesc(BorrowRecord::getId);
        Page<BorrowRecord> result = borrowRecordMapper.selectPage(PageHelper.of(page, size), wrapper);
        return PageHelper.convert(result, voSupport.toBorrowVOs(result.getRecords()));
    }

    @Override
    public IPage<BorrowVO> page(long page, long size, String status, Long equipmentId, String keyword) {
        CurrentUser user = permissionHelper.current();
        permissionHelper.requireAdmin();
        markOverdue();
        LambdaQueryWrapper<BorrowRecord> wrapper = new LambdaQueryWrapper<>();
        if (user.isLabAdmin()) {
            List<Long> equipmentIds = scopedEquipmentIds();
            if (equipmentIds.isEmpty()) return PageHelper.empty(page, size);
            wrapper.in(BorrowRecord::getEquipmentId, equipmentIds);
        }
        wrapper.eq(status != null && !status.isBlank(), BorrowRecord::getStatus,
                        status != null ? status.trim() : null)
                .eq(equipmentId != null, BorrowRecord::getEquipmentId, equipmentId);
        if (keyword != null && !keyword.isBlank()) {
            // 按借用人姓名/用户名或设备名称/编号模糊匹配（先查ID再 in，避免拼 SQL）
            String kw = keyword.trim();
            List<Long> borrowerIds = userMapper.selectList(new LambdaQueryWrapper<User>()
                            .like(User::getRealName, kw).or().like(User::getUsername, kw)
                            .select(User::getId))
                    .stream().map(User::getId).toList();
            List<Long> matchedEquipmentIds = equipmentMapper.selectList(new LambdaQueryWrapper<Equipment>()
                            .like(Equipment::getName, kw).or().like(Equipment::getCode, kw)
                            .select(Equipment::getId))
                    .stream().map(Equipment::getId).toList();
            if (borrowerIds.isEmpty() && matchedEquipmentIds.isEmpty()) {
                return PageHelper.empty(page, size);
            }
            wrapper.and(w -> {
                if (!borrowerIds.isEmpty()) w.in(BorrowRecord::getBorrowerId, borrowerIds);
                if (!matchedEquipmentIds.isEmpty()) {
                    if (!borrowerIds.isEmpty()) w.or();
                    w.in(BorrowRecord::getEquipmentId, matchedEquipmentIds);
                }
            });
        }
        wrapper.orderByDesc(BorrowRecord::getApplyAt).orderByDesc(BorrowRecord::getId);
        Page<BorrowRecord> result = borrowRecordMapper.selectPage(PageHelper.of(page, size), wrapper);
        return PageHelper.convert(result, voSupport.toBorrowVOs(result.getRecords()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BorrowVO approve(Long borrowId) {
        CurrentUser user = permissionHelper.current();
        permissionHelper.requireAdmin();
        BorrowRecord record = requireRecord(borrowId);
        Equipment equipment = requireEquipment(record.getEquipmentId());
        permissionHelper.assertManageEquipment(equipment);
        if (!BorrowStatus.PENDING_APPROVAL.name().equals(record.getStatus())) {
            throw BusinessException.conflict("仅待审批的申请可以审批通过");
        }
        // 再次校验设备仍可借，并以状态条件更新锁定设备：并发下只有一个审批能成功
        int equipmentRows = transitionEquipment(equipment.getId(),
                DeviceStatus.AVAILABLE.name(), DeviceStatus.PENDING_PICKUP.name());
        if (equipmentRows == 0) {
            throw BusinessException.conflict("设备已被借出或状态已变更，审批失败");
        }
        int borrowRows = borrowRecordMapper.update(null, new LambdaUpdateWrapper<BorrowRecord>()
                .eq(BorrowRecord::getId, borrowId)
                .eq(BorrowRecord::getStatus, BorrowStatus.PENDING_APPROVAL.name())
                .set(BorrowRecord::getStatus, BorrowStatus.APPROVED_PENDING_PICKUP.name())
                .set(BorrowRecord::getApproverId, user.id())
                .setSql("version = version + 1"));
        if (borrowRows == 0) {
            throw BusinessException.conflict("该申请状态已变更，请刷新后重试");
        }
        operationLogService.log("BORROW_APPROVE", "borrow_record", borrowId,
                "审批通过借用设备 " + equipment.getCode() + "，等待领用");
        return toVO(requireRecord(borrowId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BorrowVO reject(Long borrowId, String reason) {
        CurrentUser user = permissionHelper.current();
        permissionHelper.requireAdmin();
        if (reason == null || reason.isBlank()) {
            throw BusinessException.badRequest("驳回必须填写原因");
        }
        BorrowRecord record = requireRecord(borrowId);
        Equipment equipment = requireEquipment(record.getEquipmentId());
        permissionHelper.assertManageEquipment(equipment);
        int rows = borrowRecordMapper.update(null, new LambdaUpdateWrapper<BorrowRecord>()
                .eq(BorrowRecord::getId, borrowId)
                .eq(BorrowRecord::getStatus, BorrowStatus.PENDING_APPROVAL.name())
                .set(BorrowRecord::getStatus, BorrowStatus.REJECTED.name())
                .set(BorrowRecord::getApproverId, user.id())
                .set(BorrowRecord::getRejectReason, reason.trim())
                .setSql("version = version + 1"));
        if (rows == 0) {
            throw BusinessException.conflict("仅待审批的申请可以驳回");
        }
        operationLogService.log("BORROW_REJECT", "borrow_record", borrowId,
                "驳回借用申请，原因：" + reason.trim());
        return toVO(requireRecord(borrowId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BorrowVO pickup(Long borrowId) {
        CurrentUser user = permissionHelper.current();
        BorrowRecord record = requireRecord(borrowId);
        Equipment equipment = requireEquipment(record.getEquipmentId());
        // 借用者本人确认领用，或管理该实验室的管理员代确认
        if (!user.id().equals(record.getBorrowerId())) {
            permissionHelper.assertManageEquipment(equipment);
        }
        int borrowRows = borrowRecordMapper.update(null, new LambdaUpdateWrapper<BorrowRecord>()
                .eq(BorrowRecord::getId, borrowId)
                .eq(BorrowRecord::getStatus, BorrowStatus.APPROVED_PENDING_PICKUP.name())
                .set(BorrowRecord::getStatus, BorrowStatus.BORROWED.name())
                .set(BorrowRecord::getPickupAt, LocalDateTime.now())
                .setSql("version = version + 1"));
        if (borrowRows == 0) {
            throw BusinessException.conflict("仅已通过待领用的申请可以确认领用");
        }
        int equipmentRows = transitionEquipment(equipment.getId(),
                DeviceStatus.PENDING_PICKUP.name(), DeviceStatus.BORROWED.name());
        if (equipmentRows == 0) {
            throw BusinessException.conflict("设备状态异常，领用失败");
        }
        operationLogService.log("BORROW_PICKUP", "borrow_record", borrowId,
                "确认领用设备 " + equipment.getCode() + " " + equipment.getName());
        return toVO(requireRecord(borrowId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BorrowVO returnApply(Long borrowId) {
        CurrentUser user = permissionHelper.current();
        BorrowRecord record = requireRecord(borrowId);
        if (!user.id().equals(record.getBorrowerId()) && !user.isSystemAdmin()) {
            throw BusinessException.forbidden("只能登记自己借用记录的归还");
        }
        if (!BorrowRules.canReturnApply(record.getStatus())) {
            throw BusinessException.conflict("仅借出中/已逾期的记录可以登记归还");
        }
        int rows = borrowRecordMapper.update(null, new LambdaUpdateWrapper<BorrowRecord>()
                .eq(BorrowRecord::getId, borrowId)
                .in(BorrowRecord::getStatus, BorrowStatus.BORROWED.name(), BorrowStatus.OVERDUE.name())
                .set(BorrowRecord::getStatus, BorrowStatus.RETURN_PENDING.name())
                .set(BorrowRecord::getReturnApplyAt, LocalDateTime.now())
                .setSql("version = version + 1"));
        if (rows == 0) {
            throw BusinessException.conflict("记录状态已变更，请刷新后重试");
        }
        operationLogService.log("BORROW_RETURN_APPLY", "borrow_record", borrowId, "登记归还，等待管理员验收");
        return toVO(requireRecord(borrowId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BorrowVO returnAccept(Long borrowId, boolean damaged, String remark) {
        CurrentUser user = permissionHelper.current();
        permissionHelper.requireAdmin();
        BorrowRecord record = requireRecord(borrowId);
        Equipment equipment = requireEquipment(record.getEquipmentId());
        permissionHelper.assertManageEquipment(equipment);
        int borrowRows = borrowRecordMapper.update(null, new LambdaUpdateWrapper<BorrowRecord>()
                .eq(BorrowRecord::getId, borrowId)
                .eq(BorrowRecord::getStatus, BorrowStatus.RETURN_PENDING.name())
                .set(BorrowRecord::getStatus, BorrowStatus.RETURNED.name())
                .set(BorrowRecord::getActualReturnAt, LocalDateTime.now())
                .setSql("version = version + 1"));
        if (borrowRows == 0) {
            throw BusinessException.conflict("仅归还待验收的记录可以验收");
        }
        String targetDeviceStatus = damaged
                ? DeviceStatus.MAINTENANCE.name() : DeviceStatus.AVAILABLE.name();
        int equipmentRows = transitionEquipment(equipment.getId(),
                DeviceStatus.BORROWED.name(), targetDeviceStatus);
        if (equipmentRows == 0) {
            throw BusinessException.conflict("设备状态异常，验收失败");
        }
        if (damaged) {
            // 损坏自动生成维修单，报修人为验收管理员，故障描述带验收备注
            RepairRecord repair = new RepairRecord();
            repair.setEquipmentId(equipment.getId());
            repair.setReporterId(user.id());
            repair.setFaultDescription("归还验收发现损坏"
                    + (remark != null && !remark.isBlank() ? "：" + remark.trim() : ""));
            repair.setStatus(RepairStatus.PENDING.name());
            repair.setReportedAt(LocalDateTime.now());
            repairRecordMapper.insert(repair);
            operationLogService.log("REPAIR_CREATE", "repair_record", repair.getId(),
                    "归还验收损坏自动生成维修单，设备 " + equipment.getCode());
        }
        operationLogService.log("BORROW_RETURN_ACCEPT", "borrow_record", borrowId,
                "归还验收完成，设备 " + equipment.getCode()
                        + (damaged ? " 损坏转维修" : " 恢复可借")
                        + (remark != null && !remark.isBlank() ? "，备注：" + remark.trim() : ""));
        return toVO(requireRecord(borrowId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BorrowVO renew(Long borrowId, LocalDateTime expectedReturnAt) {
        CurrentUser user = permissionHelper.current();
        BorrowRecord record = requireRecord(borrowId);
        if (!user.id().equals(record.getBorrowerId())) {
            throw BusinessException.forbidden("只能对自己的借用记录申请续借");
        }
        int maxRenewCount = settingsService.getInt("maxRenewCount", 2);
        int renewCount = record.getRenewCount() != null ? record.getRenewCount() : 0;
        if (!BorrowRules.canRenew(record.getStatus(), renewCount, maxRenewCount)) {
            throw BusinessException.conflict("当前状态不可续借或已达续借次数上限（" + maxRenewCount + " 次）");
        }
        LocalDateTime now = LocalDateTime.now();
        if (!expectedReturnAt.isAfter(now)) {
            throw BusinessException.badRequest("续借后的预计归还时间必须晚于当前时间");
        }
        if (!expectedReturnAt.isAfter(record.getExpectedReturnAt())) {
            throw BusinessException.badRequest("续借后的预计归还时间必须晚于原应还时间");
        }
        int rows = borrowRecordMapper.update(null, new LambdaUpdateWrapper<BorrowRecord>()
                .eq(BorrowRecord::getId, borrowId)
                .in(BorrowRecord::getStatus, BorrowStatus.BORROWED.name(), BorrowStatus.OVERDUE.name())
                .set(BorrowRecord::getStatus, BorrowStatus.RENEW_PENDING.name())
                .set(BorrowRecord::getRenewExpectedReturnAt, expectedReturnAt)
                .setSql("version = version + 1"));
        if (rows == 0) {
            throw BusinessException.conflict("记录状态已变更，请刷新后重试");
        }
        operationLogService.log("BORROW_RENEW_APPLY", "borrow_record", borrowId,
                "申请续借至 " + expectedReturnAt + "，等待审批");
        return toVO(requireRecord(borrowId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BorrowVO renewApprove(Long borrowId) {
        permissionHelper.requireAdmin();
        BorrowRecord record = requireRecord(borrowId);
        Equipment equipment = requireEquipment(record.getEquipmentId());
        permissionHelper.assertManageEquipment(equipment);
        if (!BorrowStatus.RENEW_PENDING.name().equals(record.getStatus())
                || record.getRenewExpectedReturnAt() == null) {
            throw BusinessException.conflict("仅续借待审批的记录可以审批通过");
        }
        int renewCount = record.getRenewCount() != null ? record.getRenewCount() : 0;
        int rows = borrowRecordMapper.update(null, new LambdaUpdateWrapper<BorrowRecord>()
                .eq(BorrowRecord::getId, borrowId)
                .eq(BorrowRecord::getStatus, BorrowStatus.RENEW_PENDING.name())
                .set(BorrowRecord::getStatus, BorrowStatus.BORROWED.name())
                .set(BorrowRecord::getExpectedReturnAt, record.getRenewExpectedReturnAt())
                .set(BorrowRecord::getRenewExpectedReturnAt, null)
                .set(BorrowRecord::getRenewCount, renewCount + 1)
                .setSql("version = version + 1"));
        if (rows == 0) {
            throw BusinessException.conflict("记录状态已变更，请刷新后重试");
        }
        operationLogService.log("BORROW_RENEW_APPROVE", "borrow_record", borrowId,
                "续借审批通过，新应还时间 " + record.getRenewExpectedReturnAt());
        return toVO(requireRecord(borrowId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BorrowVO renewReject(Long borrowId, String reason) {
        permissionHelper.requireAdmin();
        BorrowRecord record = requireRecord(borrowId);
        Equipment equipment = requireEquipment(record.getEquipmentId());
        permissionHelper.assertManageEquipment(equipment);
        String backStatus = BorrowRules.statusAfterRenewReject(
                record.getExpectedReturnAt(), LocalDateTime.now());
        int rows = borrowRecordMapper.update(null, new LambdaUpdateWrapper<BorrowRecord>()
                .eq(BorrowRecord::getId, borrowId)
                .eq(BorrowRecord::getStatus, BorrowStatus.RENEW_PENDING.name())
                .set(BorrowRecord::getStatus, backStatus)
                .set(BorrowRecord::getRenewExpectedReturnAt, null)
                .setSql("version = version + 1"));
        if (rows == 0) {
            throw BusinessException.conflict("仅续借待审批的记录可以驳回");
        }
        operationLogService.log("BORROW_RENEW_REJECT", "borrow_record", borrowId,
                "续借审批驳回" + (reason != null && !reason.isBlank() ? "，原因：" + reason.trim() : ""));
        return toVO(requireRecord(borrowId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BorrowVO cancel(Long borrowId) {
        CurrentUser user = permissionHelper.current();
        BorrowRecord record = requireRecord(borrowId);
        if (!user.id().equals(record.getBorrowerId()) && !user.isSystemAdmin()) {
            throw BusinessException.forbidden("只能取消自己的借用申请");
        }
        if (!BorrowRules.canCancel(record.getStatus())) {
            throw BusinessException.conflict("仅待审批/待领用的申请可以取消");
        }
        boolean releaseEquipment = BorrowStatus.APPROVED_PENDING_PICKUP.name().equals(record.getStatus());
        int rows = borrowRecordMapper.update(null, new LambdaUpdateWrapper<BorrowRecord>()
                .eq(BorrowRecord::getId, borrowId)
                .in(BorrowRecord::getStatus,
                        BorrowStatus.PENDING_APPROVAL.name(),
                        BorrowStatus.APPROVED_PENDING_PICKUP.name())
                .set(BorrowRecord::getStatus, BorrowStatus.CANCELLED.name())
                .setSql("version = version + 1"));
        if (rows == 0) {
            throw BusinessException.conflict("记录状态已变更，请刷新后重试");
        }
        if (releaseEquipment) {
            Equipment equipment = requireEquipment(record.getEquipmentId());
            int equipmentRows = transitionEquipment(equipment.getId(),
                    DeviceStatus.PENDING_PICKUP.name(), DeviceStatus.AVAILABLE.name());
            if (equipmentRows == 0) {
                throw BusinessException.conflict("设备状态异常，取消失败");
            }
        }
        operationLogService.log("BORROW_CANCEL", "borrow_record", borrowId, "取消借用申请");
        return toVO(requireRecord(borrowId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int markOverdue() {
        return borrowRecordMapper.update(null, new LambdaUpdateWrapper<BorrowRecord>()
                .eq(BorrowRecord::getStatus, BorrowStatus.BORROWED.name())
                .lt(BorrowRecord::getExpectedReturnAt, LocalDateTime.now())
                .set(BorrowRecord::getStatus, BorrowStatus.OVERDUE.name())
                .setSql("version = version + 1"));
    }

    /** 设备状态条件更新（乐观并发控制核心）：仅当当前状态为 from 时才改为 to。 */
    private int transitionEquipment(Long equipmentId, String from, String to) {
        return equipmentMapper.update(null, new LambdaUpdateWrapper<Equipment>()
                .eq(Equipment::getId, equipmentId)
                .eq(Equipment::getStatus, from)
                .set(Equipment::getStatus, to)
                .setSql("version = version + 1"));
    }

    private List<Long> scopedEquipmentIds() {
        List<Long> labIds = permissionHelper.myLabIds();
        if (labIds.isEmpty()) return List.of();
        return equipmentMapper.selectList(new LambdaQueryWrapper<Equipment>()
                        .in(Equipment::getLabId, labIds).select(Equipment::getId))
                .stream().map(Equipment::getId).toList();
    }

    private BorrowRecord requireRecord(Long borrowId) {
        BorrowRecord record = borrowRecordMapper.selectById(borrowId);
        if (record == null) throw BusinessException.notFound("借用记录不存在");
        return record;
    }

    private Equipment requireEquipment(Long equipmentId) {
        Equipment equipment = equipmentMapper.selectById(equipmentId);
        if (equipment == null) throw BusinessException.notFound("设备不存在");
        return equipment;
    }

    private BorrowVO toVO(BorrowRecord record) {
        return voSupport.toBorrowVOs(List.of(record)).get(0);
    }
}
