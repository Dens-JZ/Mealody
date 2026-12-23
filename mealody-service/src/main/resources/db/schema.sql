-- =============================================================
-- 食序 Mealody · mealody-service 建库脚本（M1.3）
-- 依据：09-mealody-service需求文档 §四、12-数据字典与字段映射
-- 约定：MySQL 8 / utf8mb4；时间存 UTC；软删用 deleted_at
-- 执行：mysql -u root -p < schema.sql
-- =============================================================

CREATE DATABASE IF NOT EXISTS mealody
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE mealody;

-- -------------------------------------------------------------
-- 1. admin_user 后台账号（MVP 只有一行，初始账号由环境变量写入）
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS admin_user (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username      VARCHAR(64)  NOT NULL COMMENT '登录名',
    password_hash VARCHAR(128) NOT NULL COMMENT 'BCrypt 哈希，不存明文',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间(UTC)',
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间(UTC)',
    PRIMARY KEY (id),
    UNIQUE KEY uk_admin_username (username)
) ENGINE = InnoDB COMMENT = '后台单用户账号';

-- -------------------------------------------------------------
-- 2. mp_user 小程序用户（首次登录即注册）
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS mp_user (
    id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    openid     VARCHAR(64) NOT NULL COMMENT '微信 openid',
    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '首次登录时间(UTC)',
    updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间(UTC)',
    PRIMARY KEY (id),
    UNIQUE KEY uk_mp_user_openid (openid)
) ENGINE = InnoDB COMMENT = '小程序用户';

-- -------------------------------------------------------------
-- 3. mp_user_prefs 推荐设置（一人一行；updated_at 兼作冲突比较）
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS mp_user_prefs (
    user_id          BIGINT   NOT NULL COMMENT '对应 mp_user.id',
    people_count     INT      NOT NULL DEFAULT 3 COMMENT '用餐人数，≥1',
    dish_count       INT      NOT NULL DEFAULT 4 COMMENT '每桌菜数，2~8',
    dish_count_custom TINYINT(1) NOT NULL DEFAULT 0 COMMENT '用户是否手动改过菜数',
    taste_codes     JSON      NULL COMMENT '口味编码数组，可空',
    avoid_codes     JSON      NULL COMMENT '忌口编码数组，可空',
    cuisine_codes   JSON      NULL COMMENT '菜系编码数组；空=全部菜系',
    onboarding_done TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否完成或跳过首次引导',
    created_at      DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间(UTC)',
    updated_at      DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间(UTC)，冲突比较用',
    PRIMARY KEY (user_id)
) ENGINE = InnoDB COMMENT = '小程序用户推荐设置';

-- -------------------------------------------------------------
-- 4. mp_user_table 今日桌（草稿+已确认同表；一天可多桌）
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS mp_user_table (
    id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id       BIGINT      NOT NULL COMMENT '所属用户',
    table_date    DATE        NOT NULL COMMENT '桌日期（东八区日历日）',
    name          VARCHAR(10) NULL COMMENT '桌名；未确认可空，确认后必填，≤10字',
    status        VARCHAR(16) NOT NULL DEFAULT 'draft' COMMENT 'draft 草稿 / confirmed 已选好',
    sort_index    INT         NOT NULL DEFAULT 0 COMMENT '当天已确认桌的顺序',
    recipe_ids    JSON        NOT NULL COMMENT '菜谱 id 有序数组',
    avoid_warning TINYINT(1)  NOT NULL DEFAULT 0 COMMENT '是否出现过忌口降级提示',
    shopping_json JSON        NULL COMMENT '清单快照：分组/名称/用量/勾选/手动加项',
    created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间(UTC)',
    updated_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间(UTC)，冲突比较用',
    PRIMARY KEY (id),
    KEY idx_table_user_date (user_id, table_date, status)
) ENGINE = InnoDB COMMENT = '用户桌（今日草稿与已确认/历史）';

-- -------------------------------------------------------------
-- 5. recipe 菜谱
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS recipe (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    name            VARCHAR(64)  NOT NULL COMMENT '菜名',
    cuisine_code    VARCHAR(32)  NOT NULL COMMENT '菜系字典 code',
    dish_type       VARCHAR(32)  NOT NULL COMMENT '类型字典 code：荤菜/素菜/汤/下饭/快手',
    minutes         INT          NULL COMMENT '耗时（分钟）',
    difficulty      VARCHAR(32)  NULL COMMENT '难度',
    intro           VARCHAR(255) NULL COMMENT '简介',
    cover_image_url VARCHAR(512) NULL COMMENT '封面 URL；上架必填',
    emoji           VARCHAR(16)  NULL COMMENT '可选 emoji',
    ingredients     JSON         NULL COMMENT '食材 [{name, amount, group}]，group：肉蛋水产/蔬菜豆品/调料辅料',
    steps           JSON         NULL COMMENT '步骤字符串数组，允许 **加粗**',
    tips            TEXT         NULL COMMENT '小贴士',
    pairing         VARCHAR(255) NULL COMMENT '配菜建议',
    taste_tags      JSON         NULL COMMENT '口味标签 code 数组',
    health_tags     JSON         NULL COMMENT '健康标签数组',
    avoid_tags      JSON         NULL COMMENT '忌口标签 code 数组，命中忌口用',
    status          VARCHAR(16)  NOT NULL DEFAULT 'draft' COMMENT 'draft/published/unpublished',
    sort_weight     INT          NOT NULL DEFAULT 0 COMMENT '列表排序权重',
    source          VARCHAR(16)  NOT NULL DEFAULT '原创' COMMENT '原创/整理/种子',
    version         INT          NOT NULL DEFAULT 0 COMMENT '行版本号（乐观锁）',
    deleted_at      DATETIME     NULL COMMENT '软删时间，NULL=未删',
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间(UTC)',
    updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间(UTC)',
    PRIMARY KEY (id),
    KEY idx_recipe_status (status, deleted_at),
    KEY idx_recipe_cuisine (cuisine_code),
    KEY idx_recipe_dish_type (dish_type)
) ENGINE = InnoDB COMMENT = '菜谱';

-- -------------------------------------------------------------
-- 6. dict_item 四类字典（菜系/菜品类型/口味/忌口）
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dict_item (
    id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    type       VARCHAR(32) NOT NULL COMMENT 'cuisine/dish_category/taste/avoid',
    code       VARCHAR(32) NOT NULL COMMENT '稳定编码，菜谱引用，新建后不改',
    name       VARCHAR(64) NOT NULL COMMENT '显示名',
    sort       INT         NOT NULL DEFAULT 0 COMMENT '排序',
    enabled    TINYINT(1)  NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 停用',
    created_at  DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间(UTC)',
    updated_at  DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间(UTC)',
    PRIMARY KEY (id),
    UNIQUE KEY uk_dict_type_code (type, code),
    KEY idx_dict_type (type, enabled, sort)
) ENGINE = InnoDB COMMENT = '字典项';

-- -------------------------------------------------------------
-- 7. post 帖子（轮播文案来源；正文禁外链）
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS post (
    id                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    column_name        VARCHAR(64)  NULL COMMENT '栏目（展示别名 kicker）',
    title              VARCHAR(128) NOT NULL COMMENT '标题',
    subtitle           VARCHAR(255) NULL COMMENT '副标题',
    byline             VARCHAR(128) NULL COMMENT '署名行',
    emoji              VARCHAR(16)  NULL COMMENT '可选 emoji',
    cover_image_url    VARCHAR(512) NULL COMMENT '封面 URL，可选',
    cover_style        VARCHAR(64)  NULL COMMENT '无图时的渐变预设',
    body_markdown      MEDIUMTEXT   NULL COMMENT '简单 Markdown 正文',
    related_recipe_ids JSON         NULL COMMENT '关联菜谱 id 数组（P0）',
    status             VARCHAR(16)  NOT NULL DEFAULT 'draft' COMMENT 'draft 草稿 / published 已发布',
    deleted_at         DATETIME     NULL COMMENT '软删时间，NULL=未删',
    created_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间(UTC)',
    updated_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间(UTC)',
    PRIMARY KEY (id),
    KEY idx_post_status (status, deleted_at)
) ENGINE = InnoDB COMMENT = '帖子';

-- -------------------------------------------------------------
-- 8. carousel_slot 轮播位（只绑帖子+排序+启停，文案取帖子）
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS carousel_slot (
    id         BIGINT     NOT NULL AUTO_INCREMENT COMMENT '主键',
    post_id    BIGINT     NOT NULL COMMENT '绑定帖子',
    sort       INT        NOT NULL DEFAULT 0 COMMENT '轮播顺序',
    enabled    TINYINT(1) NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 停用',
    created_at DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间(UTC)',
    updated_at DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间(UTC)',
    PRIMARY KEY (id),
    KEY idx_carousel_post (post_id),
    KEY idx_carousel_enabled (enabled, sort)
) ENGINE = InnoDB COMMENT = '首页轮播位';

-- -------------------------------------------------------------
-- 9. notice 公告（生效期空=长期）
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS notice (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    title        VARCHAR(128) NOT NULL COMMENT '标题',
    body         TEXT         NOT NULL COMMENT '正文',
    pinned       TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '1 置顶',
    enabled      TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 停用',
    start_at     DATETIME     NULL COMMENT '生效开始(UTC)，空=立即',
    end_at       DATETIME     NULL COMMENT '生效结束(UTC)，空=长期',
    published_at DATETIME     NULL COMMENT '展示日期(UTC)',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间(UTC)',
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间(UTC)',
    PRIMARY KEY (id),
    KEY idx_notice_enabled (enabled, pinned, published_at)
) ENGINE = InnoDB COMMENT = '公告';

-- -------------------------------------------------------------
-- 10. content_meta 全局内容版本（一行，从 1 起）
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS content_meta (
    id              BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    content_version BIGINT   NOT NULL DEFAULT 1 COMMENT '全局内容版本，发布类操作 +1',
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间(UTC)',
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间(UTC)',
    PRIMARY KEY (id)
) ENGINE = InnoDB COMMENT = '内容版本元数据';

-- content_meta 固定一行；重复执行脚本不会产生多行
INSERT INTO content_meta (id, content_version)
SELECT 1, 1 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM content_meta WHERE id = 1);
