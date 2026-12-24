package com.djz.mealody.mp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 小程序用户推荐设置（09 §4.3 / 12 §七）：一人一行，user_id 主键；updated_at 兼作冲突比较 */
@Data
@TableName("mp_user_prefs")
public class MpUserPrefs {

    @TableId(type = IdType.INPUT)
    private Long userId;

    /** 用餐人数，≥1 */
    private Integer peopleCount;

    /** 每桌菜数 2~8；未手改过时 = 人数+1 夹在 2~8 */
    private Integer dishCount;

    /** 用户是否手动改过菜数 */
    private Boolean dishCountCustom;

    /** JSON: string[] 口味编码，可空 */
    private String tasteCodes;

    /** JSON: string[] 忌口编码，可空 */
    private String avoidCodes;

    /** JSON: string[] 菜系编码；空 = 全部菜系 */
    private String cuisineCodes;

    /** 是否完成或跳过首次引导 */
    private Boolean onboardingDone;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
