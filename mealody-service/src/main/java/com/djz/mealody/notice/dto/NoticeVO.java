package com.djz.mealody.notice.dto;

import java.time.OffsetDateTime;

/** 公告返回；时间统一按 UTC 的 ISO-8601 输出 */
public record NoticeVO(
        Long id,
        String title,
        String body,
        Boolean pinned,
        Boolean enabled,
        OffsetDateTime startAt,
        OffsetDateTime endAt,
        OffsetDateTime publishedAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
