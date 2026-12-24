package com.djz.mealody.post.dto;

/** 轮播位返回：绑定帖子 + 排序启停 + 从帖子取出来的展示字段 */
public record CarouselSlotVO(
        Long id,
        Long postId,
        Integer sort,
        Boolean enabled,
        String title,
        String subtitle,
        String emoji,
        String columnName,
        String postStatus
) {
}
