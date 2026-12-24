package com.djz.mealody.post.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 帖子（09 §4.7 / 12）；正文为简单 Markdown，禁止外链（D29） */
@Data
@TableName("post")
public class Post {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 栏目 / kicker */
    private String columnName;

    private String title;

    private String subtitle;

    private String byline;

    private String emoji;

    private String coverImageUrl;

    /** 无图时的渐变预设 */
    private String coverStyle;

    private String bodyMarkdown;

    /** JSON: Long[] 关联菜谱 id（P0） */
    private String relatedRecipeIds;

    /** draft / published */
    private String status;

    private LocalDateTime deletedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
