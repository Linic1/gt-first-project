package com.yngs.lab.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yngs.lab.vo.OperationLogVO;

/** 操作日志查询（仅系统管理员）。 */
public interface LogService {

    IPage<OperationLogVO> page(long page, long size, String action, Long operatorId, String keyword);
}
