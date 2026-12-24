package com.djz.mealody.mp.dto;

/** bootstrap 轮播项：展示字段来自绑定帖子，kicker = 帖子 columnName（12 §六） */
public record MpCarouselVO(Long postId, String emoji, String kicker, String title, String sub) {
}
