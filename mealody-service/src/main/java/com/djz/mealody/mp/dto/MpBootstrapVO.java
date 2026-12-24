package com.djz.mealody.mp.dto;

import java.util.List;
import java.util.Map;

/** GET /api/mp/bootstrap 返回（09 §6.1）：contentVersion + 字典 + 轮播 + 公告摘要 */
public record MpBootstrapVO(
        Long contentVersion,
        Map<String, List<MpDictItemVO>> dicts,
        List<MpCarouselVO> carousel,
        List<MpNoticeSummaryVO> notices
) {
}
