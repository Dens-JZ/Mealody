package com.djz.mealody.mp.dto;

import java.time.OffsetDateTime;
import java.util.List;

/** 推荐设置返回（12 §七 camelCase）；updatedAt 给客户端下次写回时做冲突比较 */
public record PrefsVO(
        Integer peopleCount,
        Integer dishCount,
        Boolean dishCountCustom,
        List<String> tasteCodes,
        List<String> avoidCodes,
        List<String> cuisineCodes,
        OffsetDateTime updatedAt
) {
}
