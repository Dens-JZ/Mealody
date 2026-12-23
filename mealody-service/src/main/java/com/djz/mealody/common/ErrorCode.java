package com.djz.mealody.common;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    PARAM_INVALID(400, 40001, "参数不合法"),
    UNAUTHORIZED(401, 40101, "未登录或会话失效"),
    FORBIDDEN(403, 40301, "无权限"),
    NOT_FOUND(404, 40401, "资源不存在"),
    CONFLICT(409, 40901, "版本冲突或重复提交"),
    SERVER_ERROR(500, 50001, "服务器错误");

    /** 响应用的 HTTP 状态码 */
    private final int httpStatus;
    /** 响应体里的业务 code */
    private final int code;
    /** 默认提示文案 */
    private final String message;
}
