# mealody-service · 后端服务需求文档

- 状态：**定稿 v1.2**
- 版本：v1.2
- 更新日期：2026-12-23
- 工程目录：`mealody-service/`
- 依据：[01-需求文档](./01-需求文档.md) 定稿 v0.27、[03-技术选型](./03-技术选型.md)、[06-后台管理需求](./06-后台管理需求文档.md)、[12-数据字典](./12-数据字典与字段映射.md)、[13-追溯与验收](./13-需求追溯与验收用例.md)、[05-开发计划](./05-开发计划.md)

> 产品口径以 01 为准。字段名以 12 为准。本文只规定后端要做成什么样。开发由你主导；Agent 只辅导，不代替你写业务代码。  
> 本文与 10、11、12、13、14 一起构成开工基线。编码由你主导。

---

## 一、这个服务负责什么

`mealody-service` 是唯一后端。小程序和运营后台都只跟它说话。

它要同时提供三件事：

1. **内容**：菜谱、字典、帖子、轮播、公告。后台写，小程序读。
2. **账号与用户数据**：微信登录、推荐设置、今日桌、清单、历史。必须登录后才能读写。
3. **后台登录**：单用户账号密码，会话放 Redis。

它还负责推荐：按用户设置过滤菜谱，剔除近 15 天已确认桌出现过的菜，把本次候选写入 Redis SET，并提供换菜接口。

它不负责：图片上传组件、媒体库、离线同步、多角色权限。

---

## 二、技术约束

| 项 | 约定 |
| --- | --- |
| 语言 / 框架 | Java 21 + Spring Boot 3.4 或 3.5（建工程时取当时稳定版） |
| 数据访问 | MyBatis-Plus；复杂查询写 Mapper SQL |
| 主库 | MySQL 8 |
| 缓存 / 会话 | Redis 单实例 |
| 接口风格 | REST + JSON |
| 时间 | 存 UTC，接口用 ISO-8601；展示由前端转东八区 |
| 端口 | 开发 `8080` |
| 配置 | 密码、AppSecret 只放环境变量或本机 `.env`，不入库 |

统一响应：

```json
{ "code": 0, "message": "ok", "data": {} }
```

| HTTP | code | 含义 |
| --- | --- | --- |
| 400 | 40001 | 参数不合法 |
| 401 | 40101 | 未登录或会话失效 |
| 403 | 40301 | 无权限 |
| 404 | 40401 | 资源不存在 |
| 409 | 40901 | 冲突 |
| 500 | 50001 | 服务器错误 |

---

## 三、建议包结构

建工程后按这个拆，便于你自己找代码：

```text
mealody-service/
  src/main/java/.../
    MealodyApplication.java
    config/          Security、Redis、CORS、静态资源
    common/          统一响应、错误码、异常处理
    auth/            后台登录、小程序微信登录
    mp/              小程序接口
    admin/           后台接口
    recipe/ dict/ post/ notice/ user/
  src/main/resources/
    application.yml
    mapper/
    db/schema.sql
    db/seed.sql      开发期种子，可选
```

---

## 四、数据表

字段正式名以 [12-数据字典与字段映射](./12-数据字典与字段映射.md) 为准。下表写库字段。接口 JSON 用对应 camelCase。

所有业务表带 `created_at`、`updated_at`。软删用 `deleted_at`，查询默认排除已删。

### 4.1 `admin_user`

| 字段 | 说明 |
| --- | --- |
| id | 主键 |
| username | 登录名，唯一 |
| password_hash | BCrypt，不存明文 |

MVP 只有一行。初始账号用环境变量写入。

### 4.2 `mp_user`

| 字段 | 说明 |
| --- | --- |
| id | 主键 |
| openid | 微信 openid，唯一 |
| created_at | 首次登录即注册 |

### 4.3 `mp_user_prefs`

| 字段 | 说明 |
| --- | --- |
| user_id | 对应 `mp_user.id` |
| people_count | 用餐人数，默认 3 |
| dish_count | 每桌菜数，默认 4 |
| dish_count_custom | 用户是否手动改过菜数 |
| taste_codes | JSON 数组，可空 |
| avoid_codes | JSON 数组，可空 |
| cuisine_codes | JSON 数组；空 = 全部菜系 |
| onboarding_done | 是否完成或跳过首次引导 |
| updated_at | 冲突比较用 |

菜数规则：未手动改过时，`dish_count = people_count + 1`，夹在 2~8。

### 4.4 `mp_user_table`

一桌一行。草稿桌和已确认桌都存在这里。

| 字段 | 说明 |
| --- | --- |
| id | 主键 |
| user_id | 用户 |
| table_date | 日期，东八区日历日 |
| name | 桌名。未确认可空；确认后必填，≤10 字 |
| status | `draft` 草稿 / `confirmed` 已选好 |
| sort_index | 当天已确认桌的顺序 |
| recipe_ids | JSON 数组，有序 |
| avoid_warning | 是否出现过忌口降级提示 |
| shopping_json | 清单快照：分组、名称、用量、勾选、手动加项 |
| updated_at | 冲突比较用 |

同一用户同一天可以有多张 `confirmed` 桌，也可以有一张正在编辑的 `draft`。历史保留；小程序首页只展示近 30 天已确认桌。

### 4.5 `recipe`

| 字段 | 说明 |
| --- | --- |
| id | 主键 |
| name | 菜名 |
| cuisine_code | 菜系字典 code |
| dish_type | 荤菜 / 素菜 / 汤 / 下饭 / 快手，对应 `dish_category` |
| minutes | 耗时 |
| difficulty | 难度 |
| intro | 简介 |
| cover_image_url | 封面 URL。开发期可为 `http://127.0.0.1:.../images/...`；上线须 HTTPS。上架必填 |
| emoji | 可选 |
| ingredients | JSON `[{name, amount, group}]`。`group` 取：肉蛋水产 / 蔬菜豆品 / 调料辅料 |
| steps | JSON 字符串数组，允许 `**加粗**` |
| tips | 小贴士 |
| pairing | 配菜建议 |
| taste_tags | JSON |
| health_tags | JSON |
| avoid_tags | JSON，命中忌口用 |
| status | `draft` / `published` / `unpublished` |
| sort_weight | 排序 |
| source | 原创 / 整理 / 种子 |
| version | 行版本 |
| deleted_at | 软删 |

下架或软删的菜不进推荐池。历史桌仍可按 id 取展示字段。

### 4.6 `dict_item`

| 字段 | 说明 |
| --- | --- |
| id | 主键 |
| type | `cuisine` / `dish_category` / `taste` / `avoid` |
| code | 稳定编码，给菜谱引用 |
| name | 显示名 |
| sort | 排序 |
| enabled | 启用 / 停用 |

种子建议：

- 菜系：湘、川、粤、鲁、苏、浙、闽、徽
- 类型：荤菜、素菜、汤、下饭、快手
- 口味：清淡、咸鲜、香辣、酸甜等 8~10 个
- 忌口：猪肉、牛肉、鸡肉、鱼虾、鸡蛋、奶制品、豆制品、花生坚果、小麦、辣

### 4.7 `post`

| 字段 | 说明 |
| --- | --- |
| id | 主键 |
| column_name | 栏目 / kicker |
| title | 标题 |
| subtitle | 副标题 |
| byline | 署名行 |
| emoji | 可选 |
| cover_image_url | 可选 |
| cover_style | 无图时的渐变预设，可选 |
| body_markdown | 简单 Markdown，禁止外链 |
| related_recipe_ids | JSON 数组 |
| status | 草稿 / 已发布 |
| deleted_at | 软删 |

### 4.8 `carousel_slot`

| 字段 | 说明 |
| --- | --- |
| id | 主键 |
| post_id | 绑定帖子 |
| sort | 排序 |
| enabled | 启停 |

轮播不单独存文案，展示字段从帖子取。

### 4.9 `notice`

| 字段 | 说明 |
| --- | --- |
| id | 主键 |
| title | 标题 |
| body | 正文 |
| pinned | 置顶 |
| enabled | 启停 |
| start_at / end_at | 生效期，空 = 长期 |
| published_at | 展示日期 |

### 4.10 `content_meta`

一行。`content_version` 从 1 起。后台发布菜谱、字典、帖子、轮播、公告后 +1。

---

## 五、鉴权

### 5.1 小程序

1. 小程序 `uni.login` 拿到 `code`。
2. `POST /api/mp/auth/wechat`，body：`{ "code": "..." }`。
3. 服务端用 AppId + AppSecret 向微信换 `openid`。
4. 没有用户则创建 `mp_user`。
5. 生成不透明 token，写入 Redis：`mealody:mp:token:{token}` → userId，TTL 30 天。
6. 返回 `{ token, expiresIn }`。

之后请求头：`Authorization: Bearer <token>`。

- 无 token 或 Redis 没有：401。
- `POST /api/mp/auth/logout`：删 Redis 中该 token。
- 微信密钥只放服务端环境变量。

开发期若还没有正式小程序号，允许用本机开关走「模拟登录」：传入固定测试 openid。该开关默认关闭，且不得带到生产。是否启用模拟登录由你在开发时决定。

### 5.2 后台

1. `POST /api/admin/login`，body：`{ "username", "password" }`。
2. 校验 BCrypt。失败返回 401，不区分「用户不存在」和「密码错」。
3. 写 Redis Session：`mealody:admin:session:{id}`，TTL 12 小时。
4. 优先 `Set-Cookie`：HttpOnly。开发期跨端口可同时接受 `Authorization`。
5. 退出、改密：删 Session。

未登录访问 `/api/admin/**`（登录接口除外）一律 401。

---

## 六、小程序接口

除登录外都要小程序 token。

### 6.1 内容

**GET `/api/mp/bootstrap`**

返回：

```json
{
  "contentVersion": 3,
  "dicts": {
    "cuisine": [{ "code": "xiang", "name": "湘" }],
    "dish_category": [],
    "taste": [],
    "avoid": []
  },
  "carousel": [{ "postId": 1, "emoji": "", "kicker": "", "title": "", "sub": "" }],
  "notices": [{ "id": 1, "title": "", "summary": "", "pinned": true, "publishedAt": "" }]
}
```

字典只返回 `enabled=true`。公告只返回启用且在生效期内的，置顶优先。

**GET `/api/mp/recipes`**

查询参数：`cuisine`、`dishType`、`taste`、`q`（菜名 / 食材 / 口味关键词）。只返回 `published` 且未软删。MVP 菜量不大，允许一次返回当前筛选下的全部上架菜，供食谱库浏览。推荐不走这个列表接口。

**GET `/api/mp/recipes/{id}`**

已发布可取。若该 id 出现在当前用户历史桌中，即使已下架也返回展示字段，并带 `status`。

**GET `/api/mp/posts/{id}`**

仅已发布。正文给 Markdown 源文，并给出 `relatedRecipes` 摘要列表。

**GET `/api/mp/notices`**

当前生效公告完整列表。

### 6.2 用户数据

**GET `/api/mp/me`**

返回 prefs + `onboardingDone`。新用户 prefs 可空，由前端走默认：3 人、4 道、口味忌口空、菜系空。

**PUT `/api/mp/me/prefs`**

整份覆盖。校验：人数 ≥ 1，菜数 2~8。保存 `updated_at`。首次保存或跳过后，`onboardingDone=true`。

**GET `/api/mp/tables?from=&to=`**

默认返回今天的草稿 / 已确认桌 + 近 30 天已确认历史。

**PUT `/api/mp/tables`**

按桌保存。body 带 `id`（可空）、`tableDate`、`name`、`status`、`sortIndex`、`recipeIds`、`shopping`、`avoidWarning`、`updatedAt`。

冲突规则（01 F4.8，可测，禁止后写覆盖）：

1. 请求必须带客户端持有的 `updatedAt`。
2. 若请求 `updatedAt` **早于** 服务器当前 `updated_at`，返回 HTTP 409、`code=40901`，正文带服务器当前副本。不改库。
3. 若请求 `updatedAt` **等于或晚于** 服务器当前值，保存成功，并把服务器 `updated_at` 写成**服务器当前时间**，不用客户端时钟覆盖。
4. 客户端收到 409 后，用返回的服务器副本替换本地，不做合并弹窗。
5. `PUT /api/mp/me/prefs` 用同一规则。

**DELETE `/api/mp/tables/{id}`**

删除今天的某一桌。只能删当前用户自己的桌。

**DELETE `/api/mp/me/data`**

清空该用户 prefs 与全部桌。不删 `mp_user` 本身。之后 `onboardingDone=false`。

### 6.3 推荐

细则以 [14-推荐算法](./14-推荐算法.md) 为准。

**POST `/api/mp/recommend`**

按当前用户设置过滤上架菜，剔除近 15 天已确认桌出现过的菜，生成 `recommendId`，把候选写入 Redis SET `mealody:mp:reco:{recommendId}`，再返回这一桌。

**POST `/api/mp/recommend/swap`**

body：`recommendId`、`recipeId`、当前桌 `recipeIds`。从该 SET 排除当前菜和本桌已有菜后，随机返回一道。

---

## 七、后台接口

除登录外都要后台 Session。列表分页：`page` 从 1，`size` 默认 20、最大 100。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/admin/login` | 登录 |
| POST | `/api/admin/logout` | 退出 |
| GET | `/api/admin/me` | 当前会话 |
| GET/POST | `/api/admin/recipes` | 列表 / 新建 |
| GET/PUT | `/api/admin/recipes/{id}` | 详情 / 保存 |
| POST | `/api/admin/recipes/{id}/publish` | 上架 |
| POST | `/api/admin/recipes/{id}/unpublish` | 下架 |
| POST | `/api/admin/recipes/unpublish-batch` | 批量下架 |
| DELETE | `/api/admin/recipes/{id}` | 软删 |
| GET/POST | `/api/admin/dicts` | 按 `type` 筛选；新建 |
| PUT | `/api/admin/dicts/{id}` | 改名、排序、启停 |
| GET/POST | `/api/admin/posts` | 列表 / 新建 |
| GET/PUT | `/api/admin/posts/{id}` | 详情 / 保存 |
| GET/PUT | `/api/admin/carousel` | 轮播位列表与整表保存 |
| GET/POST | `/api/admin/notices` | 列表 / 新建 |
| GET/PUT | `/api/admin/notices/{id}` | 详情 / 保存 |

发布类写操作成功后：

1. `content_version + 1`
2. 删除 Redis：`mealody:content_version`、`mealody:dict`、`mealody:bootstrap`

上架菜谱时校验：`name`、`cuisine_code`、`cover_image_url`、至少 1 个食材、至少 1 个步骤。

帖子 Markdown 保存时拒绝外链语法和可点击的 `http://` / `https://` 链接（D29）。

---

## 八、Redis 与回源

| 键 | 用途 |
| --- | --- |
| `mealody:content_version` | 当前内容版本 |
| `mealody:dict` | 启用中的四类字典 |
| `mealody:bootstrap` | 小程序 bootstrap |
| `mealody:admin:session:{id}` | 后台会话 |
| `mealody:mp:token:{token}` | 小程序登录 |
| `mealody:mp:reco:{recommendId}` | 本次推荐候选 SET，含 userId |

只读内容接口：先读 Redis，没有再读 MySQL 并回填。Redis 连不上时回源 MySQL，并打错误日志。后台登录在 Redis 不可用时必须失败，返回明确错误，不能假装登录成功。

---

## 九、图片

- 开发期文件放约定目录，例如仓库旁 `data/images/` 或项目内 `data/images/`，服务映射 `/images/**`。
- 接口和库里只存 URL 字符串。
- 本服务不提供上传接口。
- 上线由 Nginx 反代 `/images/**` 为 HTTPS。

---

## 十、本机怎么跑通

1. 安装 JDK 21、Maven、MySQL 8、Redis。
2. 建库 `mealody`，执行 `schema.sql`。
3. 配置环境变量：数据库、Redis、微信 AppId/Secret、后台初始账号。
4. 启动后访问 `/api/admin/me`，未登录应 401。
5. 执行 seed。节奏见下一节。

`application.yml` 示例只放占位符，真实密码不进仓库。可另给 `.env.example`。

### 10.1 种子数据节奏

| 阶段 | 已上架菜数量 | 用途 |
| --- | --- | --- |
| M1 联调 | ≥ 8 道，荤、素、汤都有 | 先把接口和小程序跑通 |
| M2 核心闭环验收 | ≥ 30 道，以湘菜为主；参考荤 12 / 素 12 / 汤 6 | 推荐、换菜、忌口可测 |
| 上线前 | 60~80 道 | 降低重复感 |

来源与版权：

- 文案须原创整理或参考公开家常做法后重写，不直接搬运他人菜谱正文和步骤。
- 封面图用自有拍摄、已获授权素材，或明确可商用的图；不爬取他人图片。
- `source` 记 `原创` / `整理` / `种子`。
- 开发期可用本机 SQL / 脚本灌库。后台不做导入页。

---

## 十一、验收

| 编号 | 验收 |
| --- | --- |
| S1 | 服务能连上 MySQL、Redis 并启动 |
| S2 | 未登录访问后台业务接口返回 401 |
| S3 | 后台登录成功后能增改菜谱并上架 |
| S4 | 上架后 `content_version` 增加，bootstrap 缓存失效 |
| S5 | 小程序 token 能拉 bootstrap 和菜谱 |
| S6 | 无 token 不能拉用户数据和内容 |
| S7 | 保存 prefs / tables 后，换设备用同一用户能读到 |
| S8 | 清除账号数据后 prefs 与桌为空 |
| S9 | 下架菜不出现在 `/api/mp/recipes`，历史按 id 仍能取详情 |
| S10 | 同一用户同一天能保存多张已确认桌 |
| S11 | 过期 `updatedAt` 的 prefs / tables 写入返回 409，库中仍是较新版本 |
| S12 | 推荐接口按用户设置过滤，并剔除近 15 天已确认菜 |
| S13 | 换菜从该次 `recommendId` 的 Redis SET 随机返回，且不返回别人的集合 |

---

## 十二、明确不做

- 文件上传、媒体库
- 批量导入产品接口
- 多管理员、操作日志
- 微服务、消息队列、Redis 集群

---

## 变更记录

| 版本 | 日期 | 变更内容 |
| --- | --- | --- |
| v0.1 | 2026-12-21 | 初稿：按 01/03/06 写出 mealody-service 的表、接口、鉴权与验收 |
| v0.2 | 2026-12-22 | 冲突改为可测的较新时间规则；字段改跟 12；补 seed 节奏与版权；验收补 409 |
| v0.3 | 2026-12-22 | 推荐改到服务端；新增推荐 / 换菜接口和 Redis 候选集合 |
| v1.0 | 2026-12-22 | 用户确认定稿 |
| v1.1 | 2026-12-23 | 对齐 03 v1.4：开发期端口由 8080 改为 **8578**，正文第二节端口表按 8578 执行。另：工程采用 Maven profile（dev/prod）+ Spring profile 联动切换环境配置，属实现层，不改接口 |
| v1.2 | 2026-12-23 | 修正拼写：工程目录与库名 mealoy → mealody；§三 包结构类名同步为 MealodyApplication |
