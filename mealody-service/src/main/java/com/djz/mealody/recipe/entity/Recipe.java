package com.djz.mealody.recipe.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 菜谱（09 §4.5 / 12）。JSON 列以字符串存，Service 层用 Jackson 转对象 */
@Data
@TableName("recipe")
public class Recipe {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String cuisineCode;

    private String dishType;

    private Integer minutes;

    private String difficulty;

    private String intro;

    private String coverImageUrl;

    private String emoji;

    /** JSON: [{name, amount, group}] */
    private String ingredients;

    /** JSON: string[]，允许 **加粗** */
    private String steps;

    private String tips;

    private String pairing;

    /** JSON: string[] */
    private String tasteTags;

    /** JSON: string[] */
    private String healthTags;

    /** JSON: string[] */
    private String avoidTags;

    /** draft / published / unpublished */
    private String status;

    private Integer sortWeight;

    /** 原创 / 整理 / 种子 */
    private String source;

    private Integer version;

    /** 软删时间，NULL = 未删 */
    private LocalDateTime deletedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
