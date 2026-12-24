package com.yngs.lab.entity;

import com.baomidou.mybatisplus.annotation.TableName;

/** 角色（SYSTEM_ADMIN/LAB_ADMIN/BORROWER）（表 sys_role） */
@TableName("sys_role")
public class Role extends BaseEntity {

    private String code;
    private String name;
    private String remark;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
