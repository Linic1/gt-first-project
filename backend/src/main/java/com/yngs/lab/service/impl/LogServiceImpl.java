package com.yngs.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yngs.lab.common.PageHelper;
import com.yngs.lab.entity.OperationLog;
import com.yngs.lab.mapper.OperationLogMapper;
import com.yngs.lab.service.LogService;
import com.yngs.lab.service.PermissionHelper;
import com.yngs.lab.service.VoSupport;
import com.yngs.lab.vo.OperationLogVO;
import org.springframework.stereotype.Service;

/** 操作日志查询实现。 */
@Service
public class LogServiceImpl implements LogService {

    private final OperationLogMapper operationLogMapper;
    private final PermissionHelper permissionHelper;
    private final VoSupport voSupport;

    public LogServiceImpl(OperationLogMapper operationLogMapper, PermissionHelper permissionHelper,
                          VoSupport voSupport) {
        this.operationLogMapper = operationLogMapper;
        this.permissionHelper = permissionHelper;
        this.voSupport = voSupport;
    }

    @Override
    public IPage<OperationLogVO> page(long page, long size, String action, Long operatorId, String keyword) {
        permissionHelper.requireSystemAdmin();
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<OperationLog>()
                .eq(action != null && !action.isBlank(), OperationLog::getAction,
                        action != null ? action.trim() : null)
                .eq(operatorId != null, OperationLog::getOperatorId, operatorId)
                .like(keyword != null && !keyword.isBlank(), OperationLog::getDetail,
                        keyword != null ? keyword.trim() : null)
                .orderByDesc(OperationLog::getCreatedAt)
                .orderByDesc(OperationLog::getId);
        Page<OperationLog> result = operationLogMapper.selectPage(PageHelper.of(page, size), wrapper);
        return PageHelper.convert(result, voSupport.toLogVOs(result.getRecords()));
    }
}
