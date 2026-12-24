package com.djz.mealody.recipe.dto;

import java.time.LocalDateTime;
import java.util.List;

/** 菜谱详情返回 */
public record RecipeVO(
        Long id,
        String name,
        String cuisineCode,
        String dishType,
        Integer minutes,
        String difficulty,
        String intro,
        String coverImageUrl,
        String emoji,
        List<Ingredient> ingredients,
        List<String> steps,
        String tips,
        String pairing,
        List<String> tasteTags,
        List<String> healthTags,
        List<String> avoidTags,
        String status,
        Integer sortWeight,
        String source,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
