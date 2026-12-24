package com.djz.mealody.dict.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 字典项（09 §4.6 / 12）：type 取 cuisine / dish_category / taste / avoid */
@Data
@TableName("dict_item")
public class DictItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** cuisine / dish_category / taste / avoid */
    private String type;

    /** 稳定编码，菜谱引用；新建后不改 */
    private String code;

    /** 显示名 */
    private String name;

    private Integer sort;

    /** true 启用 / false 停用 */
    private Boolean enabled;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
