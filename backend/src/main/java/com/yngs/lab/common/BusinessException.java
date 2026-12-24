package com.yngs.lab.common;

/**
 * 业务异常：携带 HTTP 风格状态码（400 参数/业务规则、401 未登录、403 无权、
 * 404 不存在、409 状态冲突），由 GlobalExceptionHandler 统一转为 Result 格式。
 */
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() { return code; }

    public static BusinessException badRequest(String msg) { return new BusinessException(400, msg); }
    public static BusinessException unauthorized(String msg) { return new BusinessException(401, msg); }
    public static BusinessException forbidden(String msg) { return new BusinessException(403, msg); }
    public static BusinessException notFound(String msg) { return new BusinessException(404, msg); }
    public static BusinessException conflict(String msg) { return new BusinessException(409, msg); }
}
