package com.djz.mealody.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public  class  Result<T> {

    // 响应状态
    private int code;

    // 响应信息
    private String message;

    // 响应数据 泛型
    private T data;
    
    public static <T> Result<T> ok(T data) {
        return new Result<>(0,"ok",data);
    }

    public static <T> Result<T> fail(ErrorCode ec) {
        return new Result<>(ec.getCode(), ec.getMessage(), null);
    }

    /** 失败也允许带 data：409 要把服务器当前副本还给客户端 */
    public static <T> Result<T> fail(ErrorCode ec, String message, T data) {
        return new Result<>(ec.getCode(), message, data);
    }
}
