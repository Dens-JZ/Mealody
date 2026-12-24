package com.djz.mealody.mp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 用户桌（09 §4.4 / 12 §五）：草稿与已确认同表，一天可多桌；updated_at 兼作冲突比较 */
@Data
@TableName("mp_user_table")
public class MpUserTable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 桌日期（东八区日历日） */
    private LocalDate tableDate;

    /** 桌名：未确认可空；确认后必填，≤10 字 */
    private String name;

    /** draft 草稿 / confirmed 已选好 */
    private String status;

    /** 当天已确认桌的顺序 */
    private Integer sortIndex;

    /** JSON: Long[] 菜谱 id 有序 */
    private String recipeIds;

    /** 是否出现过忌口降级提示 */
    private Boolean avoidWarning;

    /** JSON: 清单快照 {groups:[{name, items:[{name, amount, checked, manual}]}]} */
    private String shoppingJson;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
