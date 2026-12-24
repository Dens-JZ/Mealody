package com.djz.mealody.mp.dto;

import com.djz.mealody.recipe.dto.RecipeVO;

import java.time.OffsetDateTime;
import java.util.List;

/** 桌返回：含 recipes 列表便于小程序展示（顺序与 recipeIds 一致） */
public record TableVO(
        Long id,
        String tableDate,
        String name,
        String status,
        Integer sortIndex,
        List<Long> recipeIds,
        Boolean avoidWarning,
        Object shopping,
        OffsetDateTime updatedAt,
        List<RecipeVO> recipes
) {
}
