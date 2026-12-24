package com.yngs.lab.entity;

import com.baomidou.mybatisplus.annotation.TableName;

/** 实验室（adminId 为负责的实验室管理员）（表 laboratory） */
@TableName("laboratory")
public class Laboratory extends BaseEntity {

    private String name;
    private String location;
    private Long adminId;
    private String description;
    private Integer status;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public Long getAdminId() { return adminId; }
    public void setAdminId(Long adminId) { this.adminId = adminId; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
