package com.yngs.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yngs.lab.common.BusinessException;
import com.yngs.lab.entity.Equipment;
import com.yngs.lab.entity.Laboratory;
import com.yngs.lab.mapper.LaboratoryMapper;
import com.yngs.lab.security.CurrentUser;
import com.yngs.lab.security.UserContext;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * RBAC 权限判定集中地：
 * - SYSTEM_ADMIN：全部权限；
 * - LAB_ADMIN：仅管理自己负责的实验室（laboratory.admin_id = 本人）的设备/耗材/借用审批/维修；
 * - BORROWER：只能看可借设备、自己的借用记录，提交申请/报修/续借/取消/归还登记。
 * sys_user 无 lab_id 字段，实验室归属一律以 laboratory.admin_id 为准。
 */
@Component
public class PermissionHelper {

    private final LaboratoryMapper laboratoryMapper;

    public PermissionHelper(LaboratoryMapper laboratoryMapper) {
        this.laboratoryMapper = laboratoryMapper;
    }

    public CurrentUser current() {
        CurrentUser user = UserContext.get();
        if (user == null) {
            throw BusinessException.unauthorized("未登录或登录已过期");
        }
        return user;
    }

    public void requireSystemAdmin() {
        if (!current().isSystemAdmin()) {
            throw BusinessException.forbidden("仅系统管理员可执行此操作");
        }
    }

    public void requireAdmin() {
        if (!current().isAdmin()) {
            throw BusinessException.forbidden("仅管理员可执行此操作");
        }
    }

    /** 当前用户负责的实验室ID列表（仅 LAB_ADMIN 有意义）。 */
    public List<Long> myLabIds() {
        CurrentUser user = current();
        if (!user.isLabAdmin()) return List.of();
        return laboratoryMapper.selectList(new LambdaQueryWrapper<Laboratory>()
                        .eq(Laboratory::getAdminId, user.id())
                        .select(Laboratory::getId))
                .stream().map(Laboratory::getId).toList();
    }

    /**
     * 管理范围实验室ID：SYSTEM_ADMIN 返回 null 表示不限范围；
     * LAB_ADMIN 返回自己负责的实验室；BORROWER 返回空列表。
     */
    public List<Long> scopedLabIds() {
        CurrentUser user = current();
        if (user.isSystemAdmin()) return null;
        if (user.isLabAdmin()) return myLabIds();
        return List.of();
    }

    public boolean canManageLab(Long labId) {
        CurrentUser user = current();
        if (user.isSystemAdmin()) return true;
        if (!user.isLabAdmin() || labId == null) return false;
        return laboratoryMapper.selectCount(new LambdaQueryWrapper<Laboratory>()
                .eq(Laboratory::getId, labId)
                .eq(Laboratory::getAdminId, user.id())) > 0;
    }

    public void assertManageLab(Long labId) {
        if (!canManageLab(labId)) {
            throw BusinessException.forbidden("无权管理该实验室的数据");
        }
    }

    public void assertManageEquipment(Equipment equipment) {
        assertManageLab(equipment.getLabId());
    }
}
