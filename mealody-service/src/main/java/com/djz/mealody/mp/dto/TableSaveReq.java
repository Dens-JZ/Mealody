package com.djz.mealody.mp.dto;

import java.time.OffsetDateTime;
import java.util.List;

/** PUT /api/mp/tables 请求（09 §6.2）：按桌保存，带客户端持有的 updatedAt 做冲突比较 */
public record TableSaveReq(
        Long id,
        String tableDate,
        String name,
        String status,
        Integer sortIndex,
        List<Long> recipeIds,
        Boolean avoidWarning,
        Object shopping,
        OffsetDateTime updatedAt
) {
}
