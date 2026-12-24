package com.yngs.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yngs.lab.common.BusinessException;
import com.yngs.lab.common.enums.RoleCode;
import com.yngs.lab.dto.LaboratoryRequest;
import com.yngs.lab.entity.Consumable;
import com.yngs.lab.entity.Equipment;
import com.yngs.lab.entity.Laboratory;
import com.yngs.lab.entity.Role;
import com.yngs.lab.entity.User;
import com.yngs.lab.mapper.ConsumableMapper;
import com.yngs.lab.mapper.EquipmentMapper;
import com.yngs.lab.mapper.LaboratoryMapper;
import com.yngs.lab.mapper.RoleMapper;
import com.yngs.lab.mapper.UserMapper;
import com.yngs.lab.service.LaboratoryService;
import com.yngs.lab.service.OperationLogService;
import com.yngs.lab.service.PermissionHelper;
import com.yngs.lab.service.VoSupport;
import com.yngs.lab.vo.LaboratoryVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 实验室管理实现。 */
@Service
public class LaboratoryServiceImpl implements LaboratoryService {

    private final LaboratoryMapper laboratoryMapper;
    private final EquipmentMapper equipmentMapper;
    private final ConsumableMapper consumableMapper;
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final PermissionHelper permissionHelper;
    private final OperationLogService operationLogService;
    private final VoSupport voSupport;

    public LaboratoryServiceImpl(LaboratoryMapper laboratoryMapper, EquipmentMapper equipmentMapper,
                                 ConsumableMapper consumableMapper, UserMapper userMapper,
                                 RoleMapper roleMapper, PermissionHelper permissionHelper,
                                 OperationLogService operationLogService, VoSupport voSupport) {
        this.laboratoryMapper = laboratoryMapper;
        this.equipmentMapper = equipmentMapper;
        this.consumableMapper = consumableMapper;
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.permissionHelper = permissionHelper;
        this.operationLogService = operationLogService;
        this.voSupport = voSupport;
    }

    @Override
    public List<LaboratoryVO> list(String keyword) {
        permissionHelper.current();
        LambdaQueryWrapper<Laboratory> wrapper = new LambdaQueryWrapper<Laboratory>()
                .like(keyword != null && !keyword.isBlank(), Laboratory::getName,
                        keyword != null ? keyword.trim() : null)
                .orderByAsc(Laboratory::getId);
        List<Laboratory> labs = laboratoryMapper.selectList(wrapper);
        Map<Long, String> adminNames = voSupport.userNames(
                labs.stream().map(Laboratory::getAdminId).collect(Collectors.toSet()));
        return labs.stream().map(lab -> voSupport.toLaboratoryVO(lab, adminNames.get(lab.getAdminId()),
                equipmentMapper.selectCount(new LambdaQueryWrapper<Equipment>()
                        .eq(Equipment::getLabId, lab.getId())))).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LaboratoryVO create(LaboratoryRequest request) {
        permissionHelper.requireSystemAdmin();
        validateAdmin(request.adminId());
        Laboratory lab = new Laboratory();
        lab.setName(request.name().trim());
        lab.setLocation(request.location());
        lab.setAdminId(request.adminId());
        lab.setDescription(request.description());
        lab.setStatus(request.status() != null ? request.status() : 1);
        laboratoryMapper.insert(lab);
        operationLogService.log("LAB_CREATE", "laboratory", lab.getId(), "创建实验室 " + lab.getName());
        return toVO(lab);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LaboratoryVO update(Long id, LaboratoryRequest request) {
        permissionHelper.requireSystemAdmin();
        Laboratory lab = requireLab(id);
        validateAdmin(request.adminId());
        lab.setName(request.name().trim());
        lab.setLocation(request.location());
        lab.setAdminId(request.adminId());
        lab.setDescription(request.description());
        if (request.status() != null) lab.setStatus(request.status());
        laboratoryMapper.updateById(lab);
        operationLogService.log("LAB_UPDATE", "laboratory", id, "编辑实验室 " + lab.getName());
        return toVO(lab);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        permissionHelper.requireSystemAdmin();
        Laboratory lab = requireLab(id);
        long equipmentCount = equipmentMapper.selectCount(new LambdaQueryWrapper<Equipment>()
                .eq(Equipment::getLabId, id));
        long consumableCount = consumableMapper.selectCount(new LambdaQueryWrapper<Consumable>()
                .eq(Consumable::getLabId, id));
        if (equipmentCount > 0 || consumableCount > 0) {
            throw BusinessException.conflict("实验室下仍有设备或耗材，不能删除");
        }
        laboratoryMapper.deleteById(id); // 逻辑删除
        operationLogService.log("LAB_DELETE", "laboratory", id, "删除实验室 " + lab.getName());
    }

    private Laboratory requireLab(Long id) {
        Laboratory lab = laboratoryMapper.selectById(id);
        if (lab == null) throw BusinessException.notFound("实验室不存在");
        return lab;
    }

    /** 实验室管理员必须是存在且角色为 LAB_ADMIN 的启用用户。 */
    private void validateAdmin(Long adminId) {
        if (adminId == null) return;
        User admin = userMapper.selectById(adminId);
        if (admin == null) throw BusinessException.badRequest("实验室管理员用户不存在");
        Role role = roleMapper.selectById(admin.getRoleId());
        if (role == null || !RoleCode.LAB_ADMIN.name().equals(role.getCode())) {
            throw BusinessException.badRequest("实验室管理员必须是实验室管理员角色的用户");
        }
    }

    private LaboratoryVO toVO(Laboratory lab) {
        Map<Long, String> names = voSupport.userNames(
                lab.getAdminId() != null ? List.of(lab.getAdminId()) : List.of());
        long count = equipmentMapper.selectCount(new LambdaQueryWrapper<Equipment>()
                .eq(Equipment::getLabId, lab.getId()));
        return voSupport.toLaboratoryVO(lab, names.get(lab.getAdminId()), count);
    }
}
