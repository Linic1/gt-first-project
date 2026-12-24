package com.yngs.lab.controller;

import com.yngs.lab.common.Result;
import com.yngs.lab.dto.BorrowApplyRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 借用流转接口（骨架）：申请 → 审批 → 领用 → 续借 → 归还验收。
 * 业务实现见 service.BorrowService，当前返回 501 表示尚未实现，避免假装可用。
 */
@RestController
@RequestMapping("/api/borrows")
public class BorrowController {

    @PostMapping
    public Result<Void> apply(@Valid @RequestBody BorrowApplyRequest request) {
        // TODO: 校验设备可借、写入待审批记录（待审批阶段不占用设备）
        return Result.fail(501, "借用申请接口尚未实现（项目骨架阶段）");
    }

    // TODO: 审批通过/驳回、领用确认、续借申请与审批、归还登记与验收
}
