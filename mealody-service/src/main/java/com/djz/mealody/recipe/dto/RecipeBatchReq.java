package com.djz.mealody.recipe.dto;

import java.util.List;

/** 批量下架请求 */
public record RecipeBatchReq(List<Long> ids) {
}
