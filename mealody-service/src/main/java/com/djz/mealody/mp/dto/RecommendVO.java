package com.djz.mealody.mp.dto;

import com.djz.mealody.recipe.dto.RecipeVO;

import java.util.List;

/** POST /api/mp/recommend 返回（14 §一）：recommendId + 菜列表 + 忌口降级提示 */
public record RecommendVO(String recommendId, List<RecipeVO> recipes, Boolean avoidWarning) {
}
