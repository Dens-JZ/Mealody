package com.djz.mealody.common;

import lombok.Getter;


/**
 * 业务异常类
 */
@Getter
public class BizException extends RuntimeException {
    
    private final ErrorCode errorCode;

    /** 随异常携带的响应数据，如 409 的服务器副本；一般场景为 null */
    private final Object data;

    public BizException(ErrorCode ec) {
        super(ec.getMessage());
        this.errorCode = ec;
        this.data = null;
    }

    public BizException(ErrorCode ec, String message) {
        super(message);
        this.errorCode = ec;
        this.data = null;
    }

    public BizException(ErrorCode ec, String message, Object data) {
        super(message);
        this.errorCode = ec;
        this.data = data;
    }
}
