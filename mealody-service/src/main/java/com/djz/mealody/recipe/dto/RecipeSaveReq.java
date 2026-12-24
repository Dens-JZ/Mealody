package com.djz.mealody.recipe.dto;

import java.util.List;

/** 新建 / 保存菜谱请求（10 §4.3 字段，12 camelCase） */
public record RecipeSaveReq(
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
        Integer sortWeight,
        String source
) {
}
