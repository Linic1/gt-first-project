package com.yngs.lab.service;

import com.yngs.lab.entity.Equipment;

import java.util.List;

public interface EquipmentService {

    /** 查询当前可借设备列表。 */
    List<Equipment> listAvailable();

    // TODO: 台账登记、盘点、状态变更（停用/报废走申请流程，禁止物理删除关键状态设备）
}
