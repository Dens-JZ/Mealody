package com.djz.mealody.post.dto;

import java.util.List;

/** 新建 / 保存帖子请求（10 §4.5、12 camelCase） */
public record PostSaveReq(
        String columnName,
        String title,
        String subtitle,
        String byline,
        String emoji,
        String coverImageUrl,
        String coverStyle,
        String bodyMarkdown,
        List<Long> relatedRecipeIds,
        String status
) {
}
