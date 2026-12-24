package com.djz.mealody.mp.dto;

import java.time.OffsetDateTime;

/** 小程序公告完整项（GET /api/mp/notices） */
public record MpNoticeVO(
        Long id,
        String title,
        String body,
        Boolean pinned,
        OffsetDateTime publishedAt,
        OffsetDateTime startAt,
        OffsetDateTime endAt
) {
}
