package com.djz.mealody.mp.dto;

/** 帖子关联菜谱的摘要（点进详情用） */
public record RelatedRecipeVO(
        Long id,
        String name,
        String emoji,
        String coverImageUrl,
        String cuisineCode,
        Integer minutes
) {
}
