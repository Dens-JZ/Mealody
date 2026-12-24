package com.djz.mealody.post.dto;

import java.time.LocalDateTime;

/** 后台帖子列表行 */
public record PostListItem(
        Long id,
        String columnName,
        String title,
        String subtitle,
        String emoji,
        String status,
        LocalDateTime updatedAt
) {
}
