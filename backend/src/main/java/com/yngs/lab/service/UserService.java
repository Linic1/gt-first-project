package com.yngs.lab.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yngs.lab.dto.ResetPasswordRequest;
import com.yngs.lab.dto.UserCreateRequest;
import com.yngs.lab.dto.UserUpdateRequest;
import com.yngs.lab.vo.RoleVO;
import com.yngs.lab.vo.UserVO;

import java.util.List;

/** 用户与角色管理（用户管理仅系统管理员）。 */
public interface UserService {

    IPage<UserVO> page(long page, long size, String keyword, Long roleId, Integer status);

    UserVO create(UserCreateRequest request);

    UserVO update(Long id, UserUpdateRequest request);

    void delete(Long id);

    void resetPassword(Long id, ResetPasswordRequest request);

    List<RoleVO> listRoles();
}
