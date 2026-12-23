# 食序 Mealody

一个懂用户口味、帮用户把**今天这一桌**安排明白的饮食规划小程序。

打开就能得到「今天吃什么」的答案，再按口味、忌口和菜系把这一桌配齐，并给出做法与采购清单。产品气质偏质感、克制、极简：**一日三餐，自有食序**。

| 项 | 内容 |
| --- | --- |
| 中文名 | 食序 |
| 英文名 / 工程名 | Mealody / `mealody` |
| 形态 | 微信小程序（规划：uni-app x）+ Spring Boot / MySQL + 运营后台 Vue 3 |
| 当前阶段 | 09–14 已定稿；尚未初始化代码 |
| 团队 | 单人开发 + AI 协作 |

## 在线预览

当前可点击的是产品原型，不是已上线的小程序。

| 端 | 地址 |
| --- | --- |
| 小程序原型 | https://mealoy-djz.netlify.app |
| 运营后台原型 | https://mealoy-djz.netlify.app/admin/ |

本地评审时，直接用浏览器打开：

- 小程序：`docs/原型/mealody-prototype.html`
- 运营后台：`docs/原型/admin-prototype-draft.html`

## 产品要点

- 首页直接给出今日推荐的一桌菜，减少「吃什么」的决策成本。
- 按用餐人数匹配菜数；可调整、取消，也可一天安排多桌。
- 食谱库可自由搭配成桌，推荐是入口，不是唯一路径。
- 食材清单支持勾选已买，以及「复制未买」纯文本，方便发到微信。
- 个人主体 MVP：详情页用菜品封面图，不做站内视频。
- 运营后台维护菜谱、字典、帖子与轮播、公告。

完整范围、决策记录与合规说明见文档索引。

## 目录结构

```text
Mealody/
├── README.md                 本文件
├── mealody-项目背景.md        命名由来、品牌含义与项目初衷
├── mealody-service/           后端服务（目录已建，代码未初始化）
├── mealody-admin/             后台管理端（目录已建，代码未初始化）
├── mealody-app/               小程序端（目录已建，代码未初始化）
├── docs/                     需求、协作、合规与原型
│   ├── 00-索引.md            文档入口与项目状态
│   ├── 01-需求文档.md
│   ├── 03-技术选型.md
│   ├── 04-协作规范.md
│   ├── 05-开发计划.md
│   ├── 06-后台管理需求文档.md
│   ├── 07-小程序个人主体合规核对-v10.md
│   ├── 08-小程序与后台原型对齐核对.md
│   ├── 09-mealody-service需求文档.md
│   ├── 10-mealody-admin需求文档.md
│   ├── 11-mealody-app需求文档.md
│   ├── 12-数据字典与字段映射.md
│   ├── 13-需求追溯与验收用例.md
│   ├── 14-推荐算法.md
│   ├── 同类型产品参考.md
│   └── 原型/                 可点击原型、预览图与历史归档
└── deploy/                   公网原型部署包与同步脚本
    ├── index.html            小程序公网页（由原型生成）
    ├── admin/index.html      后台公网页（由原型生成）
    ├── sync-public.ps1
    ├── sync-admin.ps1
    └── sync-all.ps1
```

文档状态、已定决策和下一步以 [`docs/00-索引.md`](docs/00-索引.md) 为准。

## 更新公网原型

改完 `docs/原型/` 下的母版后，在仓库根目录执行：

```powershell
powershell -File deploy/sync-all.ps1
```

脚本会重新生成 `deploy/index.html` 与 `deploy/admin/index.html`。随后在 `deploy/` 目录用 Netlify CLI 发布：

```powershell
cd deploy
netlify deploy --prod
```

本机的 `.netlify/` 目录只保存 CLI 状态，不纳入 Git。

## 规划技术栈

技术选型已定稿，详见 [`docs/03-技术选型.md`](docs/03-技术选型.md)：

| 层 | 已定 |
| --- | --- |
| 小程序 | uni-app x，只发微信小程序 |
| 后端 | Java 21 + Spring Boot 3 + MyBatis-Plus + MySQL 8 + Redis |
| 运营后台 | Vue 3 |
| 账号 | 必须微信登录；用户数据只存服务器；本机只留登录 token |

工程骨架尚未初始化。开发启动后，依赖目录、构建产物和本地环境文件会按 `.gitignore` 排除。

## 远程仓库

| 平台 | 地址 |
| --- | --- |
| GitHub | https://github.com/Dens-JZ/Mealody |
| Gitee | https://gitee.com/deng-jinzhang/mealody |

本地默认远程：

- `origin` → GitHub
- `gitee` → Gitee

## 协作说明

本仓库按 [`docs/04-协作规范.md`](docs/04-协作规范.md) 推进：产品范围由项目所有者拍板，文档状态以索引为准，定稿后的改动写入各文档变更记录。功能开发阶段由用户按 `09` / `10` / `11` 自己写代码；Agent 只做辅导，协助解决知识卡点，不代替实现。
