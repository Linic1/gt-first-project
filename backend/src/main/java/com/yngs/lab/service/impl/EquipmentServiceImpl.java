package com.yngs.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yngs.lab.common.enums.DeviceStatus;
import com.yngs.lab.entity.Equipment;
import com.yngs.lab.mapper.EquipmentMapper;
import com.yngs.lab.service.EquipmentService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EquipmentServiceImpl implements EquipmentService {

    private final EquipmentMapper equipmentMapper;

    public EquipmentServiceImpl(EquipmentMapper equipmentMapper) {
        this.equipmentMapper = equipmentMapper;
    }

    @Override
    public List<Equipment> listAvailable() {
        return equipmentMapper.selectList(new LambdaQueryWrapper<Equipment>()
                .eq(Equipment::getStatus, DeviceStatus.AVAILABLE.name())
                .orderByAsc(Equipment::getId));
    }
}
