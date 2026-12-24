package com.djz.mealody.mp.dto;

import java.time.OffsetDateTime;

/** bootstrap 公告摘要项 */
public record MpNoticeSummaryVO(Long id, String title, String summary, Boolean pinned, OffsetDateTime publishedAt) {
}
