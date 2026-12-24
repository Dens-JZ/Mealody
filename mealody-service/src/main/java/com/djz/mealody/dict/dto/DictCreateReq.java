package com.djz.mealody.dict.dto;

/** 新建字典项请求（10 §4.4）；code 新建后不可改 */
public record DictCreateReq(String type, String code, String name, Integer sort, Boolean enabled) {
}
