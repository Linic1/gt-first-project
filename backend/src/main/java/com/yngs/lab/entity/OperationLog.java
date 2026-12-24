package com.yngs.lab.entity;

import com.baomidou.mybatisplus.annotation.TableName;

/** 操作日志（关键状态变更全程留痕）（表 operation_log） */
@TableName("operation_log")
public class OperationLog extends BaseEntity {

    private Long operatorId;
    private String action;
    private String targetType;
    private Long targetId;
    private String detail;
    private String ip;

    public Long getOperatorId() { return operatorId; }
    public void setOperatorId(Long operatorId) { this.operatorId = operatorId; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public Long getTargetId() { return targetId; }
    public void setTargetId(Long targetId) { this.targetId = targetId; }
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
}
