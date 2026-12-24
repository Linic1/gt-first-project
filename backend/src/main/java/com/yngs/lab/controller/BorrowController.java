package com.yngs.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yngs.lab.common.Result;
import com.yngs.lab.dto.BorrowApplyRequest;
import com.yngs.lab.dto.ReasonRequest;
import com.yngs.lab.dto.RenewRequest;
import com.yngs.lab.dto.ReturnAcceptRequest;
import com.yngs.lab.service.BorrowService;
import com.yngs.lab.vo.BorrowVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 借用流转接口：申请/我的/管理列表/审批/领用/归还/续借/取消。 */
@RestController
@RequestMapping("/api/borrow")
public class BorrowController {

    private final BorrowService borrowService;

    public BorrowController(BorrowService borrowService) {
        this.borrowService = borrowService;
    }

    @PostMapping("/apply")
    public Result<BorrowVO> apply(@Valid @RequestBody BorrowApplyRequest request) {
        return Result.ok(borrowService.apply(request));
    }

    @GetMapping("/my")
    public Result<IPage<BorrowVO>> my(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String status) {
        return Result.ok(borrowService.myPage(page, size, status));
    }

    @GetMapping("/page")
    public Result<IPage<BorrowVO>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long equipmentId,
            @RequestParam(required = false) String keyword) {
        return Result.ok(borrowService.page(page, size, status, equipmentId, keyword));
    }

    @PutMapping("/{id}/approve")
    public Result<BorrowVO> approve(@PathVariable Long id) {
        return Result.ok(borrowService.approve(id));
    }

    @PutMapping("/{id}/reject")
    public Result<BorrowVO> reject(@PathVariable Long id,
                                   @Valid @RequestBody(required = false) ReasonRequest request) {
        return Result.ok(borrowService.reject(id, request != null ? request.reason() : null));
    }

    @PutMapping("/{id}/pickup")
    public Result<BorrowVO> pickup(@PathVariable Long id) {
        return Result.ok(borrowService.pickup(id));
    }

    @PutMapping("/{id}/return-apply")
    public Result<BorrowVO> returnApply(@PathVariable Long id) {
        return Result.ok(borrowService.returnApply(id));
    }

    @PutMapping("/{id}/return-accept")
    public Result<BorrowVO> returnAccept(@PathVariable Long id,
                                         @Valid @RequestBody(required = false) ReturnAcceptRequest request) {
        boolean damaged = request != null && request.damagedOrFalse();
        String remark = request != null ? request.remark() : null;
        return Result.ok(borrowService.returnAccept(id, damaged, remark));
    }

    @PutMapping("/{id}/renew")
    public Result<BorrowVO> renew(@PathVariable Long id, @Valid @RequestBody RenewRequest request) {
        return Result.ok(borrowService.renew(id, request.expectedReturnAt()));
    }

    @PutMapping("/{id}/renew-approve")
    public Result<BorrowVO> renewApprove(@PathVariable Long id) {
        return Result.ok(borrowService.renewApprove(id));
    }

    @PutMapping("/{id}/renew-reject")
    public Result<BorrowVO> renewReject(@PathVariable Long id,
                                        @Valid @RequestBody(required = false) ReasonRequest request) {
        return Result.ok(borrowService.renewReject(id, request != null ? request.reason() : null));
    }

    @PutMapping("/{id}/cancel")
    public Result<BorrowVO> cancel(@PathVariable Long id) {
        return Result.ok(borrowService.cancel(id));
    }
}
