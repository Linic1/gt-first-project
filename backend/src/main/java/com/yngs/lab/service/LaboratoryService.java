package com.yngs.lab.service;

import com.yngs.lab.dto.LaboratoryRequest;
import com.yngs.lab.vo.LaboratoryVO;

import java.util.List;

/** 实验室管理（增删改仅系统管理员；列表所有登录用户可查，用于筛选）。 */
public interface LaboratoryService {

    List<LaboratoryVO> list(String keyword);

    LaboratoryVO create(LaboratoryRequest request);

    LaboratoryVO update(Long id, LaboratoryRequest request);

    void delete(Long id);
}
