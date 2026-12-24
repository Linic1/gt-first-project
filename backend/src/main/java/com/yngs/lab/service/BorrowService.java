package com.yngs.lab.service;

/**
 * 借用流转服务（接口骨架，业务实现按任务书逐步补齐）。
 *
 * 关键约束：
 * - 待审批阶段不占用设备；审批通过后设备转为待领用并锁定。
 * - 审批通过、设备状态更新、占用记录写入必须在同一数据库事务内完成，
 *   并配合乐观锁/状态条件更新，避免同一设备被两次审批通过。
 * - 续借需管理员审批，未获批前按原到期日计算；逾期推送消息中心。
 * - 归还须经管理员验收后设备才恢复可借，损坏转维修流程。
 */
public interface BorrowService {

    /** 提交借用申请，返回借用记录ID。 */
    Long apply(Long borrowerId, Long equipmentId, java.time.LocalDateTime expectedReturnAt, String purpose);

    /** 管理员审批：通过则设备待领用，驳回则设备状态不变。 */
    void approve(Long borrowId, Long adminId, boolean passed, String reason);

    /** 领用确认：设备状态变为借出。 */
    void confirmPickup(Long borrowId, Long operatorId);

    /** 续借申请与审批。 */
    void applyRenew(Long borrowId, Long borrowerId, java.time.LocalDateTime newReturnAt);
    void approveRenew(Long borrowId, Long adminId, boolean passed, String reason);

    /** 归还登记与管理员验收（损坏时转维修）。 */
    void applyReturn(Long borrowId, Long borrowerId);
    void acceptReturn(Long borrowId, Long adminId, boolean damaged, String remark);
}
