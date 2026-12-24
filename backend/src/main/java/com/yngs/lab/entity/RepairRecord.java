package com.yngs.lab.entity;

import com.baomidou.mybatisplus.annotation.TableName;

/** 维修/报废派单记录（表 repair_record） */
@TableName("repair_record")
public class RepairRecord extends BaseEntity {

    private Long equipmentId;
    private Long reporterId;
    private Long assigneeId;
    private String faultDescription;
    private String status;
    private java.time.LocalDateTime reportedAt;
    private java.time.LocalDateTime finishedAt;
    private String result;

    public Long getEquipmentId() { return equipmentId; }
    public void setEquipmentId(Long equipmentId) { this.equipmentId = equipmentId; }
    public Long getReporterId() { return reporterId; }
    public void setReporterId(Long reporterId) { this.reporterId = reporterId; }
    public Long getAssigneeId() { return assigneeId; }
    public void setAssigneeId(Long assigneeId) { this.assigneeId = assigneeId; }
    public String getFaultDescription() { return faultDescription; }
    public void setFaultDescription(String faultDescription) { this.faultDescription = faultDescription; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public java.time.LocalDateTime getReportedAt() { return reportedAt; }
    public void setReportedAt(java.time.LocalDateTime reportedAt) { this.reportedAt = reportedAt; }
    public java.time.LocalDateTime getFinishedAt() { return finishedAt; }
    public void setFinishedAt(java.time.LocalDateTime finishedAt) { this.finishedAt = finishedAt; }
    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }
}
