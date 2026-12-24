package com.yngs.lab.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yngs.lab.dto.EquipmentRequest;
import com.yngs.lab.entity.Equipment;
import com.yngs.lab.vo.EquipmentVO;

import java.util.List;

/** 设备台账服务。 */
public interface EquipmentService {

    /** 分页查询：借用者仅见可借设备；实验室管理员仅见自己实验室设备；系统管理员全部。 */
    IPage<EquipmentVO> page(long page, long size, String keyword, String status, Long labId, String category);

    EquipmentVO getById(Long id);

    EquipmentVO create(EquipmentRequest request);

    EquipmentVO update(Long id, EquipmentRequest request);

    /** 逻辑删除（借出/待领用设备禁止删除）。 */
    void delete(Long id);

    /** 当前可借设备列表（保留骨架接口）。 */
    List<Equipment> listAvailable();
}
