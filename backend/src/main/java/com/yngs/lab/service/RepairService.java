package com.yngs.lab.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yngs.lab.dto.RepairCreateRequest;
import com.yngs.lab.vo.RepairVO;

/** 维修/报废服务。 */
public interface RepairService {

    /** 报修：设备转维修中（借出/待领用设备禁止直接报修）。 */
    RepairVO create(RepairCreateRequest request);

    /** 维修列表：借用者仅自己报修的；实验室管理员仅自己实验室；系统管理员全部。 */
    IPage<RepairVO> page(long page, long size, String status, Long equipmentId, String keyword);

    /** 派单：待派单/维修中 → 维修中并指定负责人。 */
    RepairVO assign(Long repairId, Long assigneeId);

    /** 维修完成：→已完成，设备恢复可借（已报废不恢复）。 */
    RepairVO finish(Long repairId, String result);

    /** 报废申请：待派单/维修中 → 报废待审批。 */
    RepairVO scrapApply(Long repairId);

    /** 报废审批通过（仅系统管理员）：→已报废，设备转报废。 */
    RepairVO scrapApprove(Long repairId);

    /** 报废审批驳回（仅系统管理员）：回到维修中。 */
    RepairVO scrapReject(Long repairId);
}
