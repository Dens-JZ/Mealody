package com.djz.mealody.recipe.dto;

import java.time.LocalDateTime;

/** 后台菜谱列表行（轻量字段） */
public record RecipeListItem(
        Long id,
        String name,
        String cuisineCode,
        String dishType,
        String coverImageUrl,
        String emoji,
        String status,
        LocalDateTime updatedAt
) {
}
