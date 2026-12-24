package com.djz.mealody.mp.dto;

import java.util.List;

/** 小程序帖子详情（GET /api/mp/posts/{id}）：Markdown 源文 + relatedRecipes 摘要列表（09 §6.1、12 §九） */
public record MpPostVO(
        Long id,
        String columnName,
        String title,
        String subtitle,
        String byline,
        String emoji,
        String coverImageUrl,
        String coverStyle,
        String bodyMarkdown,
        List<RelatedRecipeVO> relatedRecipes
) {
}
