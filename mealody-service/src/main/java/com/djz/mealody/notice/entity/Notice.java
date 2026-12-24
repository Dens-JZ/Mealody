package com.djz.mealody.notice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 公告（09 §4.9）：生效期空 = 长期；时间存 UTC */
@Data
@TableName("notice")
public class Notice {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String body;

    /** 1 置顶 */
    private Boolean pinned;

    /** 1 启用 */
    private Boolean enabled;

    /** 生效开始（UTC），空 = 立即 */
    private LocalDateTime startAt;

    /** 生效结束（UTC），空 = 长期 */
    private LocalDateTime endAt;

    /** 展示日期（UTC） */
    private LocalDateTime publishedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
