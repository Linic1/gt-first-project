package com.yngs.lab.entity;

import com.baomidou.mybatisplus.annotation.TableName;

/** 借用记录（status 见 BorrowStatus）（表 borrow_record） */
@TableName("borrow_record")
public class BorrowRecord extends BaseEntity {

    private Long equipmentId;
    private Long borrowerId;
    private Long approverId;
    private String status;
    private java.time.LocalDateTime applyAt;
    private java.time.LocalDateTime expectedReturnAt;
    private java.time.LocalDateTime pickupAt;
    private java.time.LocalDateTime returnApplyAt;
    private java.time.LocalDateTime actualReturnAt;
    private Integer renewCount;
    /** 续借待审批的目标应还时间（列 renew_expected_return_at，需 schema 加列）；审批通过后写入 expectedReturnAt 并清空。 */
    private java.time.LocalDateTime renewExpectedReturnAt;
    private String purpose;
    private String rejectReason;

    public Long getEquipmentId() { return equipmentId; }
    public void setEquipmentId(Long equipmentId) { this.equipmentId = equipmentId; }
    public Long getBorrowerId() { return borrowerId; }
    public void setBorrowerId(Long borrowerId) { this.borrowerId = borrowerId; }
    public Long getApproverId() { return approverId; }
    public void setApproverId(Long approverId) { this.approverId = approverId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public java.time.LocalDateTime getApplyAt() { return applyAt; }
    public void setApplyAt(java.time.LocalDateTime applyAt) { this.applyAt = applyAt; }
    public java.time.LocalDateTime getExpectedReturnAt() { return expectedReturnAt; }
    public void setExpectedReturnAt(java.time.LocalDateTime expectedReturnAt) { this.expectedReturnAt = expectedReturnAt; }
    public java.time.LocalDateTime getPickupAt() { return pickupAt; }
    public void setPickupAt(java.time.LocalDateTime pickupAt) { this.pickupAt = pickupAt; }
    public java.time.LocalDateTime getReturnApplyAt() { return returnApplyAt; }
    public void setReturnApplyAt(java.time.LocalDateTime returnApplyAt) { this.returnApplyAt = returnApplyAt; }
    public java.time.LocalDateTime getActualReturnAt() { return actualReturnAt; }
    public void setActualReturnAt(java.time.LocalDateTime actualReturnAt) { this.actualReturnAt = actualReturnAt; }
    public java.time.LocalDateTime getRenewExpectedReturnAt() { return renewExpectedReturnAt; }
    public void setRenewExpectedReturnAt(java.time.LocalDateTime renewExpectedReturnAt) { this.renewExpectedReturnAt = renewExpectedReturnAt; }
    public Integer getRenewCount() { return renewCount; }
    public void setRenewCount(Integer renewCount) { this.renewCount = renewCount; }
    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }
    public String getRejectReason() { return rejectReason; }
    public void setRejectReason(String rejectReason) { this.rejectReason = rejectReason; }
}
