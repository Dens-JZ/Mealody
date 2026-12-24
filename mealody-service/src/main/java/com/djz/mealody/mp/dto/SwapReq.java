package com.djz.mealody.mp.dto;

import java.util.List;

/** POST /api/mp/recommend/swap 请求体（12 §十）：本次推荐 id + 当前菜 + 当前桌菜谱列表 */
public record SwapReq(String recommendId, Long recipeId, List<Long> recipeIds) {
}
