package com.djz.mealody.post.dto;

import java.time.LocalDateTime;
import java.util.List;

/** 帖子详情返回 */
public record PostVO(
        Long id,
        String columnName,
        String title,
        String subtitle,
        String byline,
        String emoji,
        String coverImageUrl,
        String coverStyle,
        String bodyMarkdown,
        List<Long> relatedRecipeIds,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
