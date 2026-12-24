package com.yngs.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yngs.lab.common.BusinessException;
import com.yngs.lab.dto.ChangePasswordRequest;
import com.yngs.lab.dto.ProfileUpdateRequest;
import com.yngs.lab.dto.LoginRequest;
import com.yngs.lab.entity.Role;
import com.yngs.lab.entity.User;
import com.yngs.lab.mapper.RoleMapper;
import com.yngs.lab.mapper.UserMapper;
import com.yngs.lab.security.CurrentUser;
import com.yngs.lab.security.TokenService;
import com.yngs.lab.security.UserContext;
import com.yngs.lab.service.AuthService;
import com.yngs.lab.service.OperationLogService;
import com.yngs.lab.service.PermissionHelper;
import com.yngs.lab.service.VoSupport;
import com.yngs.lab.vo.LoginVO;
import com.yngs.lab.vo.UserVO;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 登录实现：BCrypt 校验密码散列，禁用账号拒绝登录，
 * 成功后签发随机 UUID Token（内存存储，见 TokenService 说明）。
 */
@Service
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final TokenService tokenService;
    private final OperationLogService operationLogService;
    private final PermissionHelper permissionHelper;
    private final VoSupport voSupport;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthServiceImpl(UserMapper userMapper, RoleMapper roleMapper, TokenService tokenService,
                           OperationLogService operationLogService, PermissionHelper permissionHelper,
                           VoSupport voSupport) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.tokenService = tokenService;
        this.operationLogService = operationLogService;
        this.permissionHelper = permissionHelper;
        this.voSupport = voSupport;
    }

    @Override
    public LoginVO login(LoginRequest request) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, request.username().trim()));
        // 用户不存在与密码错误统一提示，避免账号枚举
        if (user == null || user.getPasswordHash() == null
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw BusinessException.unauthorized("用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw BusinessException.forbidden("账号已被禁用，请联系管理员");
        }
        Role role = roleMapper.selectById(user.getRoleId());
        if (role == null) {
            throw BusinessException.forbidden("账号未分配角色，请联系管理员");
        }
        CurrentUser currentUser = new CurrentUser(user.getId(), user.getUsername(),
                user.getRealName(), role.getCode(), role.getName());
        String token = tokenService.issue(currentUser);
        UserContext.set(currentUser);
        try {
            operationLogService.log("LOGIN", "user", user.getId(),
                    "用户 " + user.getUsername() + " 登录成功");
        } finally {
            UserContext.clear();
        }
        return new LoginVO(token, new LoginVO.UserInfo(user.getId(), user.getUsername(),
                user.getRealName(), role.getCode(), role.getName()));
    }

    @Override
    public UserVO me() {
        CurrentUser current = permissionHelper.current();
        User user = userMapper.selectById(current.id());
        if (user == null) {
            throw BusinessException.unauthorized("账号不存在或已删除");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw BusinessException.forbidden("账号已被禁用，请联系管理员");
        }
        Role role = roleMapper.selectById(user.getRoleId());
        return voSupport.toUserVO(user, role);
    }

    @Override
    public void changePassword(ChangePasswordRequest request) {
        CurrentUser current = permissionHelper.current();
        User user = userMapper.selectById(current.id());
        if (user == null) {
            throw BusinessException.unauthorized("账号不存在或已删除");
        }
        if (user.getPasswordHash() == null
                || !passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw BusinessException.badRequest("原密码不正确");
        }
        if (request.oldPassword().equals(request.newPassword())) {
            throw BusinessException.badRequest("新密码不能与原密码相同");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userMapper.updateById(user);
        operationLogService.log("CHANGE_PASSWORD", "user", user.getId(),
                "用户 " + user.getUsername() + " 修改了登录密码");
    }

    @Override
    public UserVO updateProfile(ProfileUpdateRequest request) {
        CurrentUser current = permissionHelper.current();
        User user = userMapper.selectById(current.id());
        if (user == null) {
            throw BusinessException.unauthorized("账号不存在或已删除");
        }
        // 仅更新姓名/手机/邮箱，不接受用户名、角色、状态变更，防止越权
        user.setRealName(request.realName().trim());
        user.setPhone(request.phone());
        user.setEmail(request.email());
        userMapper.updateById(user);
        operationLogService.log("UPDATE_PROFILE", "user", user.getId(),
                "用户 " + user.getUsername() + " 更新了个人资料");
        Role role = roleMapper.selectById(user.getRoleId());
        return voSupport.toUserVO(user, role);
    }

    @Override
    public void logout(String token) {
        CurrentUser current = UserContext.get();
        tokenService.revoke(token);
        if (current != null) {
            operationLogService.log("LOGOUT", "user", current.id(),
                    "用户 " + current.username() + " 退出登录");
        }
    }
}
