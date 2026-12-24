package com.djz.mealody.mp.dto;

/**
 * 小程序登录请求（09 §5.1）：code 为 uni.login 拿到的微信登录凭证。
 * mockOpenid 仅当本机开关 wechat.mock-enabled=true 时生效（开发期模拟登录，默认关闭、不得带到生产）。
 */
public record WxLoginReq(String code, String mockOpenid) {
}
