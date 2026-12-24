package com.djz.mealody.content.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 全局内容版本（09 §4.10），固定一行 id=1，从 1 起 */
@Data
@TableName("content_meta")
public class ContentMeta {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long contentVersion;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
