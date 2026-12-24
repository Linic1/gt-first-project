package com.yngs.lab.entity;

import com.baomidou.mybatisplus.annotation.TableName;

/** 用户账号（密码为 BCrypt 加盐散列，禁止明文）（表 sys_user） */
@TableName("sys_user")
public class User extends BaseEntity {

    private String username;
    private String passwordHash;
    private String realName;
    private String phone;
    private String email;
    private Long roleId;
    private Integer status;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getRealName() { return realName; }
    public void setRealName(String realName) { this.realName = realName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
