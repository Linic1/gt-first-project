package com.yngs.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yngs.lab.common.BusinessException;
import com.yngs.lab.common.PageHelper;
import com.yngs.lab.dto.ResetPasswordRequest;
import com.yngs.lab.dto.UserCreateRequest;
import com.yngs.lab.dto.UserUpdateRequest;
import com.yngs.lab.entity.Laboratory;
import com.yngs.lab.entity.Role;
import com.yngs.lab.entity.User;
import com.yngs.lab.mapper.LaboratoryMapper;
import com.yngs.lab.mapper.RoleMapper;
import com.yngs.lab.mapper.UserMapper;
import com.yngs.lab.security.CurrentUser;
import com.yngs.lab.service.OperationLogService;
import com.yngs.lab.service.PermissionHelper;
import com.yngs.lab.service.UserService;
import com.yngs.lab.service.VoSupport;
import com.yngs.lab.vo.RoleVO;
import com.yngs.lab.vo.UserVO;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 用户管理实现：仅系统管理员；不能删除/禁用自己；密码一律 BCrypt 散列。 */
@Service
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final LaboratoryMapper laboratoryMapper;
    private final PermissionHelper permissionHelper;
    private final OperationLogService operationLogService;
    private final VoSupport voSupport;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserServiceImpl(UserMapper userMapper, RoleMapper roleMapper, LaboratoryMapper laboratoryMapper,
                           PermissionHelper permissionHelper, OperationLogService operationLogService,
                           VoSupport voSupport) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.laboratoryMapper = laboratoryMapper;
        this.permissionHelper = permissionHelper;
        this.operationLogService = operationLogService;
        this.voSupport = voSupport;
    }

    @Override
    public IPage<UserVO> page(long page, long size, String keyword, Long roleId, Integer status) {
        permissionHelper.requireSystemAdmin();
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .eq(roleId != null, User::getRoleId, roleId)
                .eq(status != null, User::getStatus, status)
                .and(keyword != null && !keyword.isBlank(), w -> w
                        .like(User::getUsername, keyword.trim())
                        .or().like(User::getRealName, keyword.trim())
                        .or().like(User::getPhone, keyword.trim()))
                .orderByAsc(User::getId);
        Page<User> result = userMapper.selectPage(PageHelper.of(page, size), wrapper);
        return PageHelper.convert(result, voSupport.toUserVOs(result.getRecords()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO create(UserCreateRequest request) {
        permissionHelper.requireSystemAdmin();
        String username = request.username().trim();
        if (userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username)) > 0) {
            throw BusinessException.conflict("用户名已存在：" + username);
        }
        Role role = resolveRole(request.roleId(), request.roleCode());
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRealName(request.realName());
        user.setPhone(request.phone());
        user.setEmail(request.email());
        user.setRoleId(role.getId());
        user.setStatus(1);
        userMapper.insert(user);
        operationLogService.log("USER_CREATE", "user", user.getId(),
                "创建用户 " + username + "，角色 " + role.getCode());
        return voSupport.toUserVO(user, role);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO update(Long id, UserUpdateRequest request) {
        CurrentUser current = permissionHelper.current();
        permissionHelper.requireSystemAdmin();
        User user = requireUser(id);
        if (request.status() != null) {
            if (request.status() != 0 && request.status() != 1) {
                throw BusinessException.badRequest("状态只能为 0（禁用）或 1（启用）");
            }
            if (id.equals(current.id()) && request.status() == 0) {
                throw BusinessException.badRequest("不能禁用自己的账号");
            }
            user.setStatus(request.status());
        }
        Role role = null;
        if (request.roleId() != null || (request.roleCode() != null && !request.roleCode().isBlank())) {
            role = resolveRole(request.roleId(), request.roleCode());
            if (id.equals(current.id()) && !role.getId().equals(user.getRoleId())) {
                throw BusinessException.badRequest("不能修改自己的角色");
            }
            user.setRoleId(role.getId());
        }
        if (request.realName() != null) user.setRealName(request.realName());
        if (request.phone() != null) user.setPhone(request.phone());
        if (request.email() != null) user.setEmail(request.email());
        userMapper.updateById(user);
        operationLogService.log("USER_UPDATE", "user", id, "编辑用户 " + user.getUsername());
        if (role == null) role = roleMapper.selectById(user.getRoleId());
        return voSupport.toUserVO(user, role);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        CurrentUser current = permissionHelper.current();
        permissionHelper.requireSystemAdmin();
        if (id.equals(current.id())) {
            throw BusinessException.badRequest("不能删除自己的账号");
        }
        User user = requireUser(id);
        long labCount = laboratoryMapper.selectCount(new LambdaQueryWrapper<Laboratory>()
                .eq(Laboratory::getAdminId, id));
        if (labCount > 0) {
            throw BusinessException.conflict("该用户仍负责 " + labCount + " 个实验室，请先更换实验室管理员");
        }
        userMapper.deleteById(id); // 逻辑删除
        operationLogService.log("USER_DELETE", "user", id, "删除用户 " + user.getUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long id, ResetPasswordRequest request) {
        permissionHelper.requireSystemAdmin();
        User user = requireUser(id);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        userMapper.updateById(user);
        operationLogService.log("USER_RESET_PASSWORD", "user", id,
                "重置用户 " + user.getUsername() + " 的密码");
    }

    @Override
    public List<RoleVO> listRoles() {
        permissionHelper.current();
        return roleMapper.selectList(new LambdaQueryWrapper<Role>().orderByAsc(Role::getId))
                .stream().map(voSupport::toRoleVO).toList();
    }

    private User requireUser(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) throw BusinessException.notFound("用户不存在");
        return user;
    }

    private Role resolveRole(Long roleId, String roleCode) {
        Role role = null;
        if (roleId != null) {
            role = roleMapper.selectById(roleId);
        } else if (roleCode != null && !roleCode.isBlank()) {
            role = roleMapper.selectOne(new LambdaQueryWrapper<Role>()
                    .eq(Role::getCode, roleCode.trim()));
        }
        if (role == null) {
            throw BusinessException.badRequest("角色不存在，请传入有效的 roleId 或 roleCode");
        }
        return role;
    }
}
