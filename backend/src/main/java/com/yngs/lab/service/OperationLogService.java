package com.yngs.lab.service;

import com.yngs.lab.entity.OperationLog;
import com.yngs.lab.mapper.OperationLogMapper;
import com.yngs.lab.security.CurrentUser;
import com.yngs.lab.security.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 操作日志写入：关键动作（登录、审批、领用、归还验收、报修、派单、报废、
 * 耗材出入库、用户/设备增删改等）统一经此留痕。IP 从当前请求读取，
 * 定时任务等无请求场景 ip 为空、operatorId 可为空（系统动作）。
 */
@Service
public class OperationLogService {

    private final OperationLogMapper operationLogMapper;

    public OperationLogService(OperationLogMapper operationLogMapper) {
        this.operationLogMapper = operationLogMapper;
    }

    public void log(String action, String targetType, Long targetId, String detail) {
        CurrentUser user = UserContext.get();
        logAs(user != null ? user.id() : null, action, targetType, targetId, detail);
    }

    public void logAs(Long operatorId, String action, String targetType, Long targetId, String detail) {
        OperationLog entry = new OperationLog();
        entry.setOperatorId(operatorId);
        entry.setAction(action);
        entry.setTargetType(targetType);
        entry.setTargetId(targetId);
        entry.setDetail(detail != null && detail.length() > 1000 ? detail.substring(0, 1000) : detail);
        entry.setIp(currentIp());
        operationLogMapper.insert(entry);
    }

    private String currentIp() {
        try {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) return null;
            HttpServletRequest request = attrs.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        } catch (Exception e) {
            return null;
        }
    }
}
