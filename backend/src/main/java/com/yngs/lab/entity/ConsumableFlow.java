package com.yngs.lab.entity;

import com.baomidou.mybatisplus.annotation.TableName;

/** 耗材出入库流水（type: IN 入库 / OUT 领用出库）（表 consumable_flow） */
@TableName("consumable_flow")
public class ConsumableFlow extends BaseEntity {

    private Long consumableId;
    private String type;
    private Integer quantity;
    private Long operatorId;
    private String remark;

    public Long getConsumableId() { return consumableId; }
    public void setConsumableId(Long consumableId) { this.consumableId = consumableId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public Long getOperatorId() { return operatorId; }
    public void setOperatorId(Long operatorId) { this.operatorId = operatorId; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
