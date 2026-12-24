package com.yngs.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yngs.lab.common.BusinessException;
import com.yngs.lab.common.PageHelper;
import com.yngs.lab.common.enums.DeviceStatus;
import com.yngs.lab.dto.EquipmentRequest;
import com.yngs.lab.entity.Equipment;
import com.yngs.lab.entity.Laboratory;
import com.yngs.lab.mapper.EquipmentMapper;
import com.yngs.lab.mapper.LaboratoryMapper;
import com.yngs.lab.security.CurrentUser;
import com.yngs.lab.service.EquipmentService;
import com.yngs.lab.service.OperationLogService;
import com.yngs.lab.service.PermissionHelper;
import com.yngs.lab.service.VoSupport;
import com.yngs.lab.vo.EquipmentVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** 设备台账实现：增删改限管理员且实验室管理员只能操作自己实验室的设备。 */
@Service
public class EquipmentServiceImpl implements EquipmentService {

    /** 编辑时允许人工设置的状态（借出/待领用/报废只能由借用、维修流程驱动）。 */
    private static final Set<String> MANUAL_STATUSES = Set.of(
            DeviceStatus.AVAILABLE.name(), DeviceStatus.DISABLED.name(), DeviceStatus.MAINTENANCE.name());

    private final EquipmentMapper equipmentMapper;
    private final LaboratoryMapper laboratoryMapper;
    private final PermissionHelper permissionHelper;
    private final OperationLogService operationLogService;
    private final VoSupport voSupport;

    public EquipmentServiceImpl(EquipmentMapper equipmentMapper, LaboratoryMapper laboratoryMapper,
                                PermissionHelper permissionHelper, OperationLogService operationLogService,
                                VoSupport voSupport) {
        this.equipmentMapper = equipmentMapper;
        this.laboratoryMapper = laboratoryMapper;
        this.permissionHelper = permissionHelper;
        this.operationLogService = operationLogService;
        this.voSupport = voSupport;
    }

    @Override
    public IPage<EquipmentVO> page(long page, long size, String keyword, String status,
                                   Long labId, String category) {
        CurrentUser user = permissionHelper.current();
        LambdaQueryWrapper<Equipment> wrapper = new LambdaQueryWrapper<>();
        if (user.isBorrower()) {
            // 借用者只能看可借设备，忽略传入的 status
            wrapper.eq(Equipment::getStatus, DeviceStatus.AVAILABLE.name());
        } else {
            if (status != null && !status.isBlank()) {
                validateStatus(status.trim());
                wrapper.eq(Equipment::getStatus, status.trim());
            }
            if (user.isLabAdmin()) {
                List<Long> myLabs = permissionHelper.myLabIds();
                if (myLabs.isEmpty()) return PageHelper.empty(page, size);
                wrapper.in(Equipment::getLabId, myLabs);
            }
        }
        wrapper.eq(labId != null, Equipment::getLabId, labId)
                .eq(category != null && !category.isBlank(), Equipment::getCategory,
                        category != null ? category.trim() : null)
                .and(keyword != null && !keyword.isBlank(), w -> w
                        .like(Equipment::getName, keyword.trim())
                        .or().like(Equipment::getCode, keyword.trim())
                        .or().like(Equipment::getBrand, keyword.trim())
                        .or().like(Equipment::getModel, keyword.trim()))
                .orderByDesc(Equipment::getCreatedAt)
                .orderByDesc(Equipment::getId);
        Page<Equipment> result = equipmentMapper.selectPage(PageHelper.of(page, size), wrapper);
        return PageHelper.convert(result, voSupport.toEquipmentVOs(result.getRecords()));
    }

    @Override
    public EquipmentVO getById(Long id) {
        CurrentUser user = permissionHelper.current();
        Equipment equipment = requireEquipment(id);
        if (user.isBorrower() && !DeviceStatus.AVAILABLE.name().equals(equipment.getStatus())) {
            throw BusinessException.forbidden("该设备当前不可借");
        }
        if (user.isLabAdmin()) {
            permissionHelper.assertManageEquipment(equipment);
        }
        Map<Long, String> labs = voSupport.labNames(List.of(equipment.getLabId()));
        return voSupport.toEquipmentVO(equipment, labs.get(equipment.getLabId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EquipmentVO create(EquipmentRequest request) {
        permissionHelper.requireAdmin();
        requireLab(request.labId());
        permissionHelper.assertManageLab(request.labId());
        String code = request.code().trim();
        if (equipmentMapper.selectCount(new LambdaQueryWrapper<Equipment>()
                .eq(Equipment::getCode, code)) > 0) {
            throw BusinessException.conflict("设备编号已存在：" + code);
        }
        String status = request.status() != null && !request.status().isBlank()
                ? request.status().trim() : DeviceStatus.AVAILABLE.name();
        if (!MANUAL_STATUSES.contains(status)) {
            throw BusinessException.badRequest("新建设备状态只能为 AVAILABLE/DISABLED/MAINTENANCE");
        }
        Equipment equipment = new Equipment();
        equipment.setCode(code);
        equipment.setName(request.name().trim());
        equipment.setCategory(request.category());
        equipment.setBrand(request.brand());
        equipment.setModel(request.model());
        equipment.setLabId(request.labId());
        equipment.setPurchaseDate(request.purchaseDate());
        equipment.setOriginalValue(request.originalValue());
        equipment.setStatus(status);
        equipmentMapper.insert(equipment);
        operationLogService.log("EQUIPMENT_CREATE", "equipment", equipment.getId(),
                "登记设备 " + code + " " + equipment.getName());
        Map<Long, String> labs = voSupport.labNames(List.of(equipment.getLabId()));
        return voSupport.toEquipmentVO(equipment, labs.get(equipment.getLabId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EquipmentVO update(Long id, EquipmentRequest request) {
        permissionHelper.requireAdmin();
        Equipment equipment = requireEquipment(id);
        permissionHelper.assertManageEquipment(equipment);
        requireLab(request.labId());
        permissionHelper.assertManageLab(request.labId()); // 跨实验室迁移也需目标实验室权限
        String code = request.code().trim();
        if (equipmentMapper.selectCount(new LambdaQueryWrapper<Equipment>()
                .eq(Equipment::getCode, code).ne(Equipment::getId, id)) > 0) {
            throw BusinessException.conflict("设备编号已存在：" + code);
        }
        if (request.status() != null && !request.status().isBlank()
                && !request.status().trim().equals(equipment.getStatus())) {
            String target = request.status().trim();
            if (!MANUAL_STATUSES.contains(target)) {
                throw BusinessException.badRequest("设备状态 " + target + " 只能由借用/维修流程变更");
            }
            if (DeviceStatus.BORROWED.name().equals(equipment.getStatus())
                    || DeviceStatus.PENDING_PICKUP.name().equals(equipment.getStatus())
                    || DeviceStatus.SCRAPPED.name().equals(equipment.getStatus())) {
                throw BusinessException.conflict("设备当前状态为 " + equipment.getStatus() + "，不能人工修改状态");
            }
            equipment.setStatus(target);
        }
        equipment.setCode(code);
        equipment.setName(request.name().trim());
        equipment.setCategory(request.category());
        equipment.setBrand(request.brand());
        equipment.setModel(request.model());
        equipment.setLabId(request.labId());
        equipment.setPurchaseDate(request.purchaseDate());
        equipment.setOriginalValue(request.originalValue());
        equipmentMapper.updateById(equipment);
        operationLogService.log("EQUIPMENT_UPDATE", "equipment", id,
                "编辑设备 " + code + " " + equipment.getName());
        Map<Long, String> labs = voSupport.labNames(List.of(equipment.getLabId()));
        return voSupport.toEquipmentVO(equipment, labs.get(equipment.getLabId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        permissionHelper.requireAdmin();
        Equipment equipment = requireEquipment(id);
        permissionHelper.assertManageEquipment(equipment);
        if (DeviceStatus.BORROWED.name().equals(equipment.getStatus())
                || DeviceStatus.PENDING_PICKUP.name().equals(equipment.getStatus())) {
            throw BusinessException.conflict("设备借出/待领用中，不能删除");
        }
        equipmentMapper.deleteById(id); // 逻辑删除，历史借用/维修记录仍可追溯
        operationLogService.log("EQUIPMENT_DELETE", "equipment", id,
                "删除设备 " + equipment.getCode() + " " + equipment.getName());
    }

    @Override
    public List<Equipment> listAvailable() {
        return equipmentMapper.selectList(new LambdaQueryWrapper<Equipment>()
                .eq(Equipment::getStatus, DeviceStatus.AVAILABLE.name())
                .orderByAsc(Equipment::getId));
    }

    private Equipment requireEquipment(Long id) {
        Equipment equipment = equipmentMapper.selectById(id);
        if (equipment == null) throw BusinessException.notFound("设备不存在");
        return equipment;
    }

    private void requireLab(Long labId) {
        Laboratory lab = laboratoryMapper.selectById(labId);
        if (lab == null) throw BusinessException.badRequest("所属实验室不存在");
        if (lab.getStatus() != null && lab.getStatus() != 1) {
            throw BusinessException.badRequest("所属实验室已停用");
        }
    }

    private void validateStatus(String status) {
        try {
            DeviceStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            throw BusinessException.badRequest("设备状态不正确：" + status);
        }
    }
}
