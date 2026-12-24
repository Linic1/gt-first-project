package com.yngs.lab.vo;

import java.time.LocalDateTime;

/** 借用记录视图（含设备/借用人/实验室名称；overdue 为动态逾期标记）。 */
public record BorrowVO(Long id, Long equipmentId, String equipmentCode, String equipmentName,
                       Long labId, String labName, Long borrowerId, String borrowerName,
                       Long approverId, String approverName, String status, String statusLabel,
                       LocalDateTime applyAt, LocalDateTime expectedReturnAt,
                       LocalDateTime renewExpectedReturnAt, LocalDateTime pickupAt,
                       LocalDateTime returnApplyAt, LocalDateTime actualReturnAt,
                       Integer renewCount, String purpose, String rejectReason, boolean overdue,
                       LocalDateTime createdAt) {
}
