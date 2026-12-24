package com.djz.mealody.post.dto;

import java.util.List;

/** 轮播位整表保存请求（09 §七 GET/PUT /api/admin/carousel） */
public record CarouselSaveReq(List<Slot> slots) {

    public record Slot(Long postId, Integer sort, Boolean enabled) {
    }
}
