package com.yngs.lab.service;

import com.yngs.lab.dto.ChangePasswordRequest;
import com.yngs.lab.dto.LoginRequest;
import com.yngs.lab.dto.ProfileUpdateRequest;
import com.yngs.lab.vo.LoginVO;
import com.yngs.lab.vo.UserVO;

/** 登录认证服务。 */
public interface AuthService {

    LoginVO login(LoginRequest request);

    /** 当前登录用户信息（回查数据库，禁用后立即失效）。 */
    UserVO me();

    void logout(String token);

    /** 当前用户修改密码（校验原密码后 BCrypt 重新散列）。 */
    void changePassword(ChangePasswordRequest request);

    /** 当前用户修改个人资料（姓名/手机/邮箱），返回更新后的用户信息。 */
    UserVO updateProfile(ProfileUpdateRequest request);
}
