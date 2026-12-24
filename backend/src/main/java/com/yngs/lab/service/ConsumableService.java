package com.yngs.lab.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yngs.lab.dto.ConsumableRequest;
import com.yngs.lab.dto.StockChangeRequest;
import com.yngs.lab.vo.ConsumableFlowVO;
import com.yngs.lab.vo.ConsumableVO;

import java.util.List;

/** 耗材服务（管理员管理，实验室管理员仅自己实验室）。 */
public interface ConsumableService {

    IPage<ConsumableVO> page(long page, long size, String keyword, Long labId);

    ConsumableVO create(ConsumableRequest request);

    ConsumableVO update(Long id, ConsumableRequest request);

    void delete(Long id);

    /** 入库：事务内加库存并写流水。 */
    ConsumableVO stockIn(Long id, StockChangeRequest request);

    /** 出库：条件更新防超卖，库存不足拒绝；事务内写流水。 */
    ConsumableVO stockOut(Long id, StockChangeRequest request);

    IPage<ConsumableFlowVO> flows(long page, long size, Long consumableId, String type);

    /** 库存预警：stock <= warning_threshold。 */
    List<ConsumableVO> warnings();
}
