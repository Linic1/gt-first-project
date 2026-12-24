package com.yngs.lab.security;

import com.yngs.lab.common.enums.RoleCode;

/** 当前登录用户上下文对象（由拦截器从 Token 解析后放入 ThreadLocal）。 */
public record CurrentUser(Long id, String username, String realName, String roleCode, String roleName) {

    public boolean isSystemAdmin() { return RoleCode.SYSTEM_ADMIN.name().equals(roleCode); }
    public boolean isLabAdmin() { return RoleCode.LAB_ADMIN.name().equals(roleCode); }
    public boolean isBorrower() { return RoleCode.BORROWER.name().equals(roleCode); }
    /** 系统管理员或实验室管理员（管理端角色）。 */
    public boolean isAdmin() { return isSystemAdmin() || isLabAdmin(); }
}
