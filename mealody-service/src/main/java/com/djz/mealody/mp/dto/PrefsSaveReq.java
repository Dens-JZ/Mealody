package com.djz.mealody.mp.dto;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * PUT /api/mp/me/prefs 整份覆盖请求（09 §6.2）。
 * updatedAt 为客户端持有的服务器版本时间；首次保存（服务器无记录）可传 null。
 */
public record PrefsSaveReq(
        Integer peopleCount,
        Integer dishCount,
        Boolean dishCountCustom,
        List<String> tasteCodes,
        List<String> avoidCodes,
        List<String> cuisineCodes,
        OffsetDateTime updatedAt
) {
}
