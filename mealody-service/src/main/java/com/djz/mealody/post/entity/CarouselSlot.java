package com.djz.mealody.post.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 轮播位（09 §4.8）：只绑帖子 + 排序 + 启停，文案展示字段从帖子取 */
@Data
@TableName("carousel_slot")
public class CarouselSlot {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long postId;

    private Integer sort;

    private Boolean enabled;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
