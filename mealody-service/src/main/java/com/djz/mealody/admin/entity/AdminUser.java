package com.djz.mealody.admin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 后台单用户账号（09 §4.1，MVP 只有一行） */
@Data
@TableName("admin_user")
public class AdminUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    /** BCrypt 哈希，不存明文 */
    private String passwordHash;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
