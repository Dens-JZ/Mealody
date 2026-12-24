package com.djz.mealody.notice.dto;

import java.time.OffsetDateTime;

/** 新建 / 保存公告请求；时间为 ISO-8601（可带 Z 或 +08:00，统一换算为 UTC 存档） */
public record NoticeSaveReq(
        String title,
        String body,
        Boolean pinned,
        Boolean enabled,
        OffsetDateTime startAt,
        OffsetDateTime endAt,
        OffsetDateTime publishedAt
) {
}
