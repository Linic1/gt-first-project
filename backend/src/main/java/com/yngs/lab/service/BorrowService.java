package com.yngs.lab.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yngs.lab.dto.BorrowApplyRequest;
import com.yngs.lab.vo.BorrowVO;

import java.time.LocalDateTime;

/**
 * 借用流转服务：申请 → 审批 → 领用 → 续借 → 归还登记 → 验收。
 * 关键约束：待审批不占用设备；审批通过在同一事务内以状态条件更新锁定设备，
 * 防并发重复审批；续借需审批，未获批前按原到期日计算；归还验收后设备才恢复可借，
 * 损坏转维修。当前用户与权限范围由 UserContext/PermissionHelper 判定。
 */
public interface BorrowService {

    /** 提交借用申请，返回借用记录视图。 */
    BorrowVO apply(BorrowApplyRequest request);

    /** 我的借用记录（仅本人）。 */
    IPage<BorrowVO> myPage(long page, long size, String status);

    /** 管理端借用列表（系统管理员全部，实验室管理员仅自己实验室设备，借用者无权）。 */
    IPage<BorrowVO> page(long page, long size, String status, Long equipmentId, String keyword);

    /** 审批通过：借用→待领用，设备 AVAILABLE→PENDING_PICKUP（条件更新防并发）。 */
    BorrowVO approve(Long borrowId);

    /** 审批驳回（必须写原因），设备状态不变。 */
    BorrowVO reject(Long borrowId, String reason);

    /** 确认领用：借用→借出中，设备→借出（借用者本人或管理该实验室的管理员可确认）。 */
    BorrowVO pickup(Long borrowId);

    /** 归还登记：借用者本人登记，借用→归还待验收。 */
    BorrowVO returnApply(Long borrowId);

    /** 归还验收：正常设备恢复可借；损坏设备转维修并自动生成维修单。 */
    BorrowVO returnAccept(Long borrowId, boolean damaged, String remark);

    /** 续借申请：借出中/逾期可申请，次数上限见系统设置 maxRenewCount（默认2）。 */
    BorrowVO renew(Long borrowId, LocalDateTime expectedReturnAt);

    /** 续借审批通过：更新应还时间、续借次数+1、状态回借出中。 */
    BorrowVO renewApprove(Long borrowId);

    /** 续借审批驳回：状态回借出中/逾期（按原应还时间判断）。 */
    BorrowVO renewReject(Long borrowId, String reason);

    /** 取消申请：仅待审批/待领用可取消，待领用取消释放设备回可借。 */
    BorrowVO cancel(Long borrowId);

    /** 逾期扫描：借出中且超应还时间的记录置为逾期，返回更新条数（定时任务调用）。 */
    int markOverdue();
}
