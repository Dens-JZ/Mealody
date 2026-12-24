package com.djz.mealody.dict.dto;

/** 修改字典项请求：只能改显示名、排序、启停；code/type 不可改（10 §4.4） */
public record DictUpdateReq(String name, Integer sort, Boolean enabled) {
}
