package com.djz.mealody.mp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 小程序用户（09 §4.2）：首次登录即注册，openid 唯一 */
@Data
@TableName("mp_user")
public class MpUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String openid;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
