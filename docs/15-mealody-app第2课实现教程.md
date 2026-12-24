# 食序 Mealody · 第 2 课实现教程（请求封装与登录）

- 状态：教程 v1.0
- 日期：2026-12-24
- 适用基线：`11-mealody-app需求文档.md` 第 2 课（v1.2）、`09-mealody-service需求文档.md` 鉴权与用户数据（v1.2）、`05-开发计划.md` M2.5
- 范围：后端 M2.5（小程序微信登录、token、未登录拦截）+ 小程序端（请求封装、登录页、tab 守卫）+ 联调验收
- 写法约定：代码由你手敲，Agent 只讲解、核错、验证；标识符用英文，注释用中文
- 前置：正式小程序号 AppID / AppSecret 已存 `mealody-service/.env`；`mp_user`、`mp_user_prefs` 表已在 `schema.sql` 建好

---

## 一、总览

第 2 课不是纯前端课。它要调 `/api/mp/auth/wechat` 和 `/api/mp/me`，而后端目前只做到 M2.2（后台字典），`/api/mp/**` 下一个接口都没有。所以顺序是：

1. 后端先补 M2.5（9 个新文件 + 改 `WebConfig`）
2. 用 curl 自测后端两条接口
3. 小程序端新建 `common/` 三个文件 + 改 4 个页面
4. 按验收清单联调

涉及文件清单：

| 端 | 文件 | 动作 |
| --- | --- | --- |
| 后端 | `config/WechatConfig.java` | 新建 |
| 后端 | `mp/entity/MpUser.java` | 新建 |
| 后端 | `mp/entity/MpUserPrefs.java` | 新建 |
| 后端 | `mp/mapper/MpUserMapper.java` | 新建 |
| 后端 | `mp/mapper/MpUserPrefsMapper.java` | 新建 |
| 后端 | `auth/MpAuthInterceptor.java` | 新建 |
| 后端 | `config/WebConfig.java` | 修改 |
| 后端 | `mp/MpAuthService.java` | 新建 |
| 后端 | `mp/MpAuthController.java` | 新建 |
| 后端 | `mp/MpMeController.java` | 新建 |
| 小程序 | `common/config.uts` | 新建 |
| 小程序 | `common/request.uts` | 新建 |
| 小程序 | `common/auth.uts` | 新建 |
| 小程序 | `pages/login/login.uvue` | 替换 |
| 小程序 | `pages/index/index.uvue` | 替换 |
| 小程序 | `pages/recipes/recipes.uvue` | 替换 |
| 小程序 | `pages/mine/mine.uvue` | 修改 |

`App.uvue`、`pages.json` 本课不动。

---

## 二、登录全流程图

```mermaid
flowchart TD
    A[打开小程序] --> B[读本机 mealody.token]
    B -->|无 token 或空串| L[停留在登录页]
    B -->|有 token| C["GET /api/mp/me<br/>Authorization: Bearer token"]
    C -->|200| HOME[switchTab 今日页]
    C -->|401 或 code=40101| L

    L --> U["点「微信登录」"]
    U --> V["uni.login  provider=weixin"]
    V --> W[微信返回临时 code]
    W --> X["POST /api/mp/auth/wechat<br/>body { code }，不带 token"]
    X --> Y["后端调 jscode2session<br/>AppID + AppSecret 换 openid"]
    Y -->|errcode 非 0| ERR[400 微信登录失败，请重试]
    Y --> Z[按 openid 查 mp_user，没有就插入]
    Z --> R["Redis 写 mealody:mp:token:{token} = userId<br/>TTL 30 天；返回 token、expiresIn"]
    R --> S[saveToken 只存 token 字符串]
    S --> M2["GET /api/mp/me 带 Bearer<br/>返回 onboardingDone、prefs"]
    M2 -->|onboardingDone=false| GUIDE["首次引导（第 3 课，本课先跳今日页）"]
    M2 -->|onboardingDone=true| HOME

    HOME --> REQ[之后所有业务请求都走 request 封装]
    REQ --> OUT1[code=0：把 data 交给页面]
    REQ --> OUT2["HTTP 401 或 code=40101：清 token，reLaunch 登录页"]
    REQ --> OUT3["请求 fail：toast 当前无网络，请重试"]
```

阶段一 · 打开小程序（启动检查）：读本机 token，没有就停在登录页；有就调 `/api/mp/me` 验证，200 进今日页，401 清 token 回登录页。

阶段二 · 登录页点「微信登录」：`uni.login` 拿 code → `POST /api/mp/auth/wechat` → 后端调微信换 openid → 查/建 `mp_user` → Redis 写 token（30 天）→ 小程序存 token → `GET /api/mp/me` → 按 `onboardingDone` 分流。

阶段三 · 之后每次业务请求：统一封装拼 URL、自动加 Bearer；三个出口分别是成功返回 data、401 踢回登录页、网络失败提示。

未登录拦截落点：三个 tab 页（index / recipes / mine）的 `onShow` 第一行调用 `ensureLogin()`，没有 token 直接 `reLaunch` 回登录页。

---

## 三、准备：确认后端启动环境变量

后端要读 `WECHAT_APPID` 和 `WECHAT_APPSECRET`。Spring 不会自动读 `.env` 文件，它们必须出现在启动时的环境变量里——和 `DB_PASSWORD` 走的是同一条路。确认 IDEA 运行配置注入的环境变量里包含这两项（用 EnvFile 插件加载 `.env` 的话应该已有，手填的话补上）。

---

## 四、后端 M2.5

目录基准：`mealody-service/src/main/java/com/djz/mealody/`

### 4.1 新建 `config/WechatConfig.java`

给"调微信"配一个带超时的 `RestClient`，避免微信慢时登录接口一直挂着。

```java
package com.djz.mealody.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** 调微信接口专用的 RestClient：单独设超时 */
@Configuration
public class WechatConfig {

    @Bean
    public RestClient wechatRestClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);   // 连微信 3 秒超时
        factory.setReadTimeout(5000);      // 等微信响应 5 秒超时
        return RestClient.builder().requestFactory(factory).build();
    }
}
```

### 4.2 新建 `mp/entity/MpUser.java`、`mp/entity/MpUserPrefs.java`

对应 `schema.sql` 里已建好的 `mp_user`、`mp_user_prefs`。

```java
package com.djz.mealody.mp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 小程序用户（09 §4.2）：首次微信登录即注册 */
@Data
@TableName("mp_user")
public class MpUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String openid;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
```

```java
package com.djz.mealody.mp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 小程序用户推荐设置（12 §七），一人一行，主键就是 user_id */
@Data
@TableName("mp_user_prefs")
public class MpUserPrefs {

    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;

    private Integer peopleCount;

    private Integer dishCount;

    private Boolean dishCountCustom;

    /** JSON 列，先按字符串存取；返回给前端前用 ObjectMapper 转成数组 */
    private String tasteCodes;

    private String avoidCodes;

    private String cuisineCodes;

    private Boolean onboardingDone;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
```

解释两点：`IdType.INPUT` 表示主键不是自增，由我们自己传（这里就是 userId）；`Boolean` 对应数据库的 `TINYINT(1)`，MyBatis-Plus 会自动转换，字段名驼峰自动映射下划线。

### 4.3 新建 `mp/mapper/MpUserMapper.java`、`mp/mapper/MpUserPrefsMapper.java`

和 `AdminUserMapper` 一样的写法，空接口继承 `BaseMapper`：

```java
package com.djz.mealody.mp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.djz.mealody.mp.entity.MpUser;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MpUserMapper extends BaseMapper<MpUser> {
}
```

```java
package com.djz.mealody.mp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.djz.mealody.mp.entity.MpUserPrefs;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MpUserPrefsMapper extends BaseMapper<MpUserPrefs> {
}
```

### 4.4 新建 `auth/MpAuthInterceptor.java`

对应后台登录的 `AdminAuthInterceptor`，但小程序只认 `Authorization: Bearer <token>`，不认 Cookie。核心就三步：取 token → 查 Redis → 有就放行、没有就写 401 JSON。

```java
package com.djz.mealody.auth;

import com.djz.mealody.common.ErrorCode;
import com.djz.mealody.common.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 小程序接口拦截器（09 §5.1）：
 * 除登录接口外，/api/mp/** 都要带 Authorization: Bearer <token>。
 * 通过后把 mpUserId、mpToken 放进 request attribute，Controller 直接取。
 */
@Component
@RequiredArgsConstructor
public class MpAuthInterceptor implements HandlerInterceptor {

    /** 03 §6.4 键约定：mealody:mp:token:{token} */
    public static final String TOKEN_PREFIX = "mealody:mp:token:";
    public static final String ATTR_USER_ID = "mpUserId";
    public static final String ATTR_TOKEN = "mpToken";

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse resp, Object handler) throws Exception {
        String token = resolveToken(req);
        String userIdStr = token == null ? null : redis.opsForValue().get(TOKEN_PREFIX + token);
        if (userIdStr != null && !userIdStr.isBlank()) {
            req.setAttribute(ATTR_USER_ID, Long.valueOf(userIdStr));
            req.setAttribute(ATTR_TOKEN, token);
            return true;
        }
        // 拦截器拒绝不走 @RestControllerAdvice，JSON 得自己写进响应（同 AdminAuthInterceptor）
        resp.setStatus(ErrorCode.UNAUTHORIZED.getHttpStatus());
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(objectMapper.writeValueAsString(Result.fail(ErrorCode.UNAUTHORIZED)));
        return false;
    }

    /** 只认 Authorization: Bearer <token> */
    private String resolveToken(HttpServletRequest req) {
        String auth = req.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            return null;
        }
        String token = auth.substring(7).trim();
        return token.isBlank() ? null : token;
    }
}
```

### 4.5 修改 `config/WebConfig.java`

在原有后台拦截器下面加一条小程序拦截器规则。改完是：

```java
package com.djz.mealody.config;

import com.djz.mealody.auth.AdminAuthInterceptor;
import com.djz.mealody.auth.MpAuthInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final AdminAuthInterceptor adminAuthInterceptor;
    private final MpAuthInterceptor mpAuthInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminAuthInterceptor)
                .addPathPatterns("/api/admin/**")
                .excludePathPatterns("/api/admin/login");   // 登录接口本身不能需要登录

        registry.addInterceptor(mpAuthInterceptor)
                .addPathPatterns("/api/mp/**")
                .excludePathPatterns("/api/mp/auth/wechat"); // 用 code 换 token 时必须免登录
    }
}
```

### 4.6 新建 `mp/MpAuthService.java`

整个后端最核心的类：code 换 openid、查/建用户、发 token、查 `/me`。

```java
package com.djz.mealody.mp;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.djz.mealody.auth.MpAuthInterceptor;
import com.djz.mealody.common.BizException;
import com.djz.mealody.common.ErrorCode;
import com.djz.mealody.mp.entity.MpUser;
import com.djz.mealody.mp.entity.MpUserPrefs;
import com.djz.mealody.mp.mapper.MpUserMapper;
import com.djz.mealody.mp.mapper.MpUserPrefsMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.env.Environment;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 小程序登录与用户信息（09 §5.1、§6.2）：
 * code → 微信 jscode2session 换 openid → 查/建 mp_user → 签发不透明 token（Redis，30 天）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MpAuthService {

    public static final Duration TOKEN_TTL = Duration.ofDays(30);

    private final MpUserMapper mpUserMapper;
    private final MpUserPrefsMapper mpUserPrefsMapper;
    private final StringRedisTemplate redis;
    private final RestClient wechatRestClient;
    private final Environment env;
    private final ObjectMapper objectMapper;

    /** POST /api/mp/auth/wechat：返回 { token, expiresIn } */
    public Map<String, Object> loginByCode(String code) {
        if (code == null || code.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "缺少微信登录 code");
        }
        String openid = exchangeOpenid(code.trim());
        Long userId = findOrCreateUser(openid);

        // 不透明 token，和后台 Session 一样用 UUID 简单生成
        String token = UUID.randomUUID().toString().replace("-", "");
        // 03 §6.4 键约定：mealody:mp:token:{token} → userId，TTL 30 天
        redis.opsForValue().set(MpAuthInterceptor.TOKEN_PREFIX + token, userId.toString(), TOKEN_TTL);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("expiresIn", TOKEN_TTL.toSeconds());
        return data;
    }

    /** POST /api/mp/auth/logout：删 Redis 键，幂等 */
    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            redis.delete(MpAuthInterceptor.TOKEN_PREFIX + token);
        }
    }

    /** GET /api/mp/me：prefs + onboardingDone；新用户 prefs 为 null，前端走默认 3 人 4 道 */
    public Map<String, Object> me(Long userId) {
        MpUserPrefs prefs = mpUserPrefsMapper.selectById(userId);
        Map<String, Object> data = new HashMap<>();
        if (prefs == null) {
            data.put("onboardingDone", false);
            data.put("prefs", null);
            return data;
        }
        data.put("onboardingDone", Boolean.TRUE.equals(prefs.getOnboardingDone()));

        Map<String, Object> p = new LinkedHashMap<>();
        p.put("peopleCount", prefs.getPeopleCount());
        p.put("dishCount", prefs.getDishCount());
        p.put("dishCountCustom", Boolean.TRUE.equals(prefs.getDishCountCustom()));
        p.put("tasteCodes", readCodes(prefs.getTasteCodes()));
        p.put("avoidCodes", readCodes(prefs.getAvoidCodes()));
        p.put("cuisineCodes", readCodes(prefs.getCuisineCodes()));
        data.put("prefs", p);
        return data;
    }

    /** 服务端调微信 jscode2session，用 code 换 openid；AppSecret 只在服务端用，绝不下发 */
    private String exchangeOpenid(String code) {
        String appId = env.getProperty("WECHAT_APPID");
        String appSecret = env.getProperty("WECHAT_APPSECRET");
        if (appId == null || appId.isBlank() || appSecret == null || appSecret.isBlank()) {
            log.error("未配置 WECHAT_APPID / WECHAT_APPSECRET 环境变量");
            throw new BizException(ErrorCode.SERVER_ERROR, "服务端未配置微信登录");
        }
        Map<String, Object> body;
        try {
            body = wechatRestClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .scheme("https").host("api.weixin.qq.com").path("/sns/jscode2session")
                            .queryParam("appid", appId)
                            .queryParam("secret", appSecret)
                            .queryParam("js_code", code)
                            .queryParam("grant_type", "authorization_code")
                            .build())
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            // 只记异常类型，不把带 secret 的 URL 打进日志
            log.error("调用微信 jscode2session 失败：{}", e.getClass().getSimpleName());
            throw new BizException(ErrorCode.SERVER_ERROR, "微信登录失败，请稍后重试");
        }
        Object openid = body == null ? null : body.get("openid");
        if (openid == null || openid.toString().isBlank()) {
            // 常见原因：code 无效/已用过（40029/40163）、AppID 与 AppSecret 不匹配（40125/40013）
            log.warn("微信登录失败：errcode={}, errmsg={}",
                    body == null ? null : body.get("errcode"),
                    body == null ? null : body.get("errmsg"));
            throw new BizException(ErrorCode.PARAM_INVALID, "微信登录失败，请重试");
        }
        return openid.toString();
    }

    /** 首次登录即注册；并发首登撞 openid 唯一索引时再查一次 */
    private Long findOrCreateUser(String openid) {
        MpUser user = selectByOpenid(openid);
        if (user == null) {
            user = new MpUser();
            user.setOpenid(openid);
            try {
                mpUserMapper.insert(user);
            } catch (DuplicateKeyException e) {
                user = selectByOpenid(openid);
            }
        }
        if (user == null) {
            throw new BizException(ErrorCode.SERVER_ERROR, "登录失败，请重试");
        }
        return user.getId();
    }

    private MpUser selectByOpenid(String openid) {
        return mpUserMapper.selectOne(new LambdaQueryWrapper<MpUser>().eq(MpUser::getOpenid, openid));
    }

    /** JSON 列转字符串数组；空或格式错按空数组处理 */
    private List<String> readCodes(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.warn("prefs 里的 JSON 字段解析失败：{}", e.getMessage());
            return List.of();
        }
    }
}
```

几个关键点：`wechatRestClient` 按类型注入 4.1 的 bean；`env.getProperty` 读环境变量，和 `AdminAccountInitializer` 同风格；微信错误只打 `errcode/errmsg`，不打带 secret 的 URL；`findOrCreateUser` 的 `DuplicateKeyException` 兜底和 `DictService` 里处理唯一键是同一个套路。

### 4.7 新建 `mp/MpAuthController.java`、`mp/MpMeController.java`

```java
package com.djz.mealody.mp;

import com.djz.mealody.auth.MpAuthInterceptor;
import com.djz.mealody.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 小程序登录 / 退出（09 §5.1） */
@RestController
@RequestMapping("/api/mp/auth")
@RequiredArgsConstructor
public class MpAuthController {

    private final MpAuthService mpAuthService;

    /** 登录在拦截器白名单里，不需要 token */
    @PostMapping("/wechat")
    public Result<Map<String, Object>> wechat(@RequestBody(required = false) Map<String, String> body) {
        String code = body == null ? null : body.get("code");
        return Result.ok(mpAuthService.loginByCode(code));
    }

    /** 退出受拦截器保护，未登录调用直接 401；token 由拦截器放进 request attribute */
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest req) {
        Object token = req.getAttribute(MpAuthInterceptor.ATTR_TOKEN);
        mpAuthService.logout(token == null ? null : token.toString());
        return Result.ok(null);
    }
}
```

```java
package com.djz.mealody.mp;

import com.djz.mealody.auth.MpAuthInterceptor;
import com.djz.mealody.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 小程序用户数据（09 §6.2） */
@RestController
@RequestMapping("/api/mp/me")
@RequiredArgsConstructor
public class MpMeController {

    private final MpAuthService mpAuthService;

    @GetMapping
    public Result<Map<String, Object>> me(HttpServletRequest req) {
        Long userId = (Long) req.getAttribute(MpAuthInterceptor.ATTR_USER_ID);
        return Result.ok(mpAuthService.me(userId));
    }
}
```

---

## 五、后端先自测（写小程序前把这一步过了）

重启后端，然后用 curl 验两条：

```bash
# 1. 不带 token 访问 /api/mp/me：应返回 HTTP 401，body 里 code=40101
curl -i http://127.0.0.1:8578/api/mp/me

# 2. 用假 code 调登录：应返回 HTTP 400，message「微信登录失败，请重试」
curl -i -X POST http://127.0.0.1:8578/api/mp/auth/wechat \
  -H "Content-Type: application/json" -d "{\"code\":\"fake\"}"
```

看第 2 条后端日志里的 `errcode`：`40029` = code 无效（符合预期，因为 code 是假的）；如果出现 `40013` 是 AppID 不对、`40125` 是 AppSecret 不对、`40164` 是本机 IP 不在微信白名单（小程序后台接口 IP 白名单），按码修配置再往下走。

---

## 六、小程序端

目录基准：`mealody-app/`

### 6.1 新建 `common/config.uts`

```ts
// 开发期后端地址：端口 8578 以后端 application.yml 为准（文档里的 8080 是旧值）
export const API_BASE = 'http://127.0.0.1:8578'

// 本机只允许存这一个键（C2）
export const TOKEN_KEY = 'mealody.token'

// 登录页路径，统一从这里引用
export const LOGIN_PAGE = '/pages/login/login'
```

### 6.2 新建 `common/request.uts`

统一请求封装，实现流程图阶段三的三个出口。注意它**不 import `auth.uts`**，而是直接用 `uni.getStorageSync` 读 token——这样 `auth.uts` 可以 import 它，两边不会循环依赖。

```ts
import { API_BASE, TOKEN_KEY, LOGIN_PAGE } from './config.uts'

// 多个请求同时 401 时，只跳一次登录页
let redirecting = false

/**
 * 统一请求封装
 * path     接口路径，如 '/api/mp/me'
 * method   'GET' / 'POST' / 'PUT' / 'DELETE'
 * data     请求体，GET 传 null
 * needAuth 是否需要带 token，默认 true；登录接口传 false
 * 成功 resolve 后端的 data；失败 reject { code, message, toasted }
 * toasted=true 表示封装层已经弹过提示，页面不要再弹一次
 */
export function request(path, method, data, needAuth = true) {
	return new Promise<any>((resolve, reject) => {
		const url = API_BASE + path
		const token = needAuth ? uni.getStorageSync(TOKEN_KEY) : ''
		// 需要登录且本机有 token 才加 Authorization，没 token 不发空 Bearer
		const header = token
			? { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + token }
			: { 'Content-Type': 'application/json' }

		uni.request({
			url: url,
			method: method,
			header: header,
			data: data,
			success: (res) => {
				const body: any = res.data || {}
				// 出口 2：HTTP 401 或业务码 40101 → 清 token 回登录页
				if (res.statusCode === 401 || body.code === 40101) {
					handleUnauthorized()
					reject({ code: 40101, message: '未登录或会话失效', toasted: true })
					return
				}
				// 出口 1：业务成功，只把 data 交给页面
				if (body.code === 0) {
					resolve(body.data)
					return
				}
				// 其它业务错误：message 交给页面决定怎么提示
				reject({
					code: body.code || res.statusCode,
					message: body.message || '请求失败',
					toasted: false
				})
			},
			fail: (err) => {
				// 出口 3：断网或后端没启动，明确提示，绝不假装成功
				console.error('请求失败：', url, err)
				uni.showToast({ title: '当前无网络，请重试', icon: 'none' })
				reject({ code: -1, message: '当前无网络，请重试', toasted: true })
			}
		})
	})
}

// 401 统一处理：清 token + 回登录页；redirecting 防并发重复 reLaunch
function handleUnauthorized() {
	uni.removeStorageSync(TOKEN_KEY)
	if (redirecting) {
		return
	}
	redirecting = true
	uni.reLaunch({
		url: LOGIN_PAGE,
		fail: (err) => console.error('reLaunch 失败：', err),
		complete: () => {
			redirecting = false
		}
	})
}
```

### 6.3 新建 `common/auth.uts`

登录、token 读写、守卫都放这里，只依赖 `config.uts` 和 `request.uts`。

```ts
import { TOKEN_KEY, LOGIN_PAGE } from './config.uts'
import { request } from './request.uts'

// 读 token：key 不存在时同步接口可能返回空字符串，空串也算未登录
export function getToken() {
	const raw = uni.getStorageSync(TOKEN_KEY)
	if (raw === null || raw === undefined || raw === '') {
		return ''
	}
	return '' + raw
}

export function saveToken(token) {
	// 只存 token 字符串本身，不要存整个返回对象
	uni.setStorageSync(TOKEN_KEY, token)
}

export function clearToken() {
	uni.removeStorageSync(TOKEN_KEY)
}

// 调 uni.login 拿微信 code（包成 Promise，方便 .then）
export function wxLogin() {
	return new Promise<string>((resolve, reject) => {
		uni.login({
			provider: 'weixin',
			success: (res) => {
				if (res.code) {
					resolve(res.code)
					return
				}
				reject({ code: -1, message: '微信登录失败，请重试', toasted: false })
			},
			fail: (err) => {
				console.error('uni.login 失败：', err)
				reject({ code: -1, message: '微信登录失败，请重试', toasted: false })
			}
		})
	})
}

// 完整登录：code → 后端换 token → 存 token
export function login() {
	return wxLogin().then((code) => {
		// needAuth=false：登录接口不需要 token，且在拦截器白名单里
		return request('/api/mp/auth/wechat', 'POST', { code: code }, false)
	}).then((data: any) => {
		saveToken(data.token)
		return data
	})
}

// 拉当前用户：{ onboardingDone, prefs }
export function fetchMe() {
	return request('/api/mp/me', 'GET', null, true)
}

// 未登录拦截：没有 token 就回登录页，返回 false 让页面停止后续逻辑
export function ensureLogin() {
	if (getToken()) {
		return true
	}
	uni.reLaunch({
		url: LOGIN_PAGE,
		fail: (err) => console.error('reLaunch 失败：', err)
	})
	return false
}

// 退出登录（第 9 课接按钮用，先把函数备好）
export function logout() {
	// 通知后端作废 token；不管成败都清本地并回登录页
	return request('/api/mp/auth/logout', 'POST', null, true).catch(() => {}).then(() => {
		clearToken()
		uni.reLaunch({ url: LOGIN_PAGE })
	})
}
```

### 6.4 修改 `pages/login/login.uvue`（整页替换）

删掉临时「进入今日页」按钮，换成真实登录 + 启动时验 token。

```vue
<template>
	<view class="page">
		<view class="hero">
			<text class="brand">食序</text>
			<text class="slogan">今天吃什么，交给我来配</text>
		</view>

		<view class="notice">
			<text class="notice-title">使用前请先登录</text>
			<text class="notice-text">推荐设置、今日桌、清单和历史都保存在服务器，需要登录后才能使用。</text>
		</view>

		<button class="login-btn" :loading="loading" :disabled="loading" @click="onWechatLogin">
			{{ loading ? '登录中...' : '微信登录' }}
		</button>
	</view>
</template>

<script setup>
	import { ref } from 'vue'
	import { getToken, login, fetchMe } from '@/common/auth.uts'

	const loading = ref(false)

	function goHome() {
		uni.switchTab({
			url: '/pages/index/index',
			fail: (err) => console.error('switchTab 失败：', err)
		})
	}

	// 进入登录页：本机有 token 就先验一次，有效直接进今日页（杀进程后免重登）
	onLoad(() => {
		if (!getToken()) {
			return
		}
		fetchMe().then(() => {
			goHome()
		}).catch(() => {
			// token 无效时 request 已清 token 并留在登录页，这里不用再提示
		})
	})

	function onWechatLogin() {
		if (loading.value) {
			return
		}
		loading.value = true
		login().then(() => {
			// 登录流程第 6 步：拉 /api/mp/me 判断是否完成首次引导
			return fetchMe()
		}).then((me: any) => {
			loading.value = false
			// 第 3 课：me.onboardingDone === false 时跳首次引导页；本课先统一进今日页
			goHome()
		}).catch((err: any) => {
			loading.value = false
			// toasted=true 表示 request 层已经弹过「无网络」，这里别重复弹
			if (!(err && err.toasted)) {
				uni.showToast({
					title: (err && err.message) ? err.message : '登录失败，请重试',
					icon: 'none'
				})
			}
		})
	}
</script>

<style>
	.page {
		min-height: 100vh;
		padding: 0 24px;
		background-color: #f7f1e6;
		display: flex;
		flex-direction: column;
	}

	.hero {
		margin-top: 120px;
		display: flex;
		flex-direction: column;
	}

	.brand {
		font-size: 30px;
		font-weight: 600;
		color: #3d342c;
	}

	.slogan {
		margin-top: 8px;
		font-size: 15px;
		color: #8c7f70;
	}

	.notice {
		margin-top: 40px;
		padding: 16px;
		border-radius: 12px;
		background-color: #ffffff;
		display: flex;
		flex-direction: column;
	}

	.notice-title {
		font-size: 15px;
		font-weight: 500;
		color: #3d342c;
	}

	.notice-text {
		margin-top: 8px;
		font-size: 13px;
		line-height: 20px;
		color: #8c7f70;
	}

	.login-btn {
		margin-top: 32px;
		height: 48px;
		line-height: 48px;
		border-radius: 24px;
		background-color: #3d342c;
		color: #ffffff;
		font-size: 16px;
	}
</style>
```

### 6.5 修改 `pages/index/index.uvue`（整页替换）

加 tab 守卫 + 一个真实业务请求验证 Bearer。

```vue
<template>
	<view>
		<text class="page-title">这里是今日页</text>
	</view>
</template>

<script setup>
	import { ensureLogin, fetchMe } from '@/common/auth.uts'

	// tab 页可能从任意入口进入，每次显示都先确认登录态
	onShow(() => {
		if (!ensureLogin()) {
			return
		}
		// 验证 token 仍有效，同时证明业务请求自动带上了 Bearer token
		fetchMe().catch((err: any) => {
			if (!(err && err.toasted)) {
				uni.showToast({
					title: (err && err.message) ? err.message : '加载失败，请重试',
					icon: 'none'
				})
			}
		})
	})
</script>

<style>
	.page-title {
		margin: 24px;
		font-size: 16px;
		color: #3d342c;
	}
</style>
```

### 6.6 修改 `pages/recipes/recipes.uvue` 和 `pages/mine/mine.uvue`

`recipes.uvue` 整页替换：

```vue
<template>
	<view>
		<text>这里是食谱库</text>
	</view>
</template>

<script setup>
	import { ensureLogin } from '@/common/auth.uts'

	onShow(() => {
		ensureLogin()
	})
</script>

<style>
</style>
```

`mine.uvue` 保留原来的跳转按钮，只加守卫：

```vue
<template>
	<view>
		<text class="page-title">这里是「我的」页</text>
		<button @click="to">跳转</button>
	</view>
</template>

<script setup>
	import { ensureLogin } from '@/common/auth.uts'

	onShow(() => {
		ensureLogin()
	})

	function to() {
		uni.navigateTo({
			url: '/pages/recipe/recipe'
		})
	}
</script>

<style>
	.page-title {
		margin: 24px;
		font-size: 16px;
		color: #3d342c;
	}
</style>
```

---

## 七、联调验收（对应文档 5 条）

1. 确认后端已重启、微信开发者工具已打开「不校验合法域名」（`manifest.json` 里 `urlCheck:false` 已设，工具里再确认一次）。
2. 开发者工具点「清缓存 → 清除全部缓存」→ 重新编译：应该**只看到登录页**。用「添加编译模式」直接启动 `pages/index/index`，应被 `ensureLogin` 踢回登录页。
3. 点「微信登录」：看后端日志没有报错 → 微信开发者工具 Network 里 `/api/mp/auth/wechat` 返回 `code: 0` → 自动 `switchTab` 进今日页。核实数据：
   - MySQL：`SELECT * FROM mp_user;` 应多一行 openid；
   - Redis：`KEYS mealody:mp:token:*` 有键，`TTL mealody:mp:token:xxx` 接近 2592000（30 天）。
4. 进今日页后 Network 里找 `/api/mp/me`，请求头应有 `Authorization: Bearer ...`（这就是「业务请求都带 token」的验收证据）。
5. 删掉 Redis 里那个 token 键（模拟会话失效），再杀掉小程序重进：`fetchMe` 收到 401 → 自动清 token 回登录页。
6. 停掉后端，重进后点登录或进首页：toast「当前无网络，请重试」，不会白屏也不假装有数据。

---

## 八、常见报错对照

| 现象 | 原因 / 处理 |
| --- | --- |
| 点登录返回 401 | `WebConfig` 忘了排除 `/api/mp/auth/wechat`，被小程序拦截器拦了 |
| 登录返回 400「微信登录失败，请重试」 | 看后端 warn 日志的 `errcode`：40029 code 无效/过期、40013 AppID 错、40125 Secret 错、40164 IP 白名单 |
| 返回 500「服务端未配置微信登录」 | 启动环境变量里没有 `WECHAT_APPID / WECHAT_APPSECRET` |
| `uni.login` 失败 | 开发者工具当前微信号不是该小程序开发者，或 `manifest.json` appid 不是正式号 |
| 请求直接 fail、提示无网络 | 后端没启动；或工具里「不校验合法域名」没勾（http://127.0.0.1 会被拦） |
| 真机预览请求失败 | 真机访问不了你电脑的 `127.0.0.1`，本课在模拟器验收即可 |
| 清 token 后仍进首页 | 某个 tab 页 `onShow` 漏写 `ensureLogin()` |
| 登录成功但下次打开又回登录页 | token 没存进去（`saveToken(data.token)` 写错字段），或 Redis 被重启清掉了（未持久化） |
| HBuilderX 对 `.uts` 报类型约束 | 把 `common/` 下三个文件改后缀为 `.ts` 并同步改 import 里的后缀（蒸汽模式默认 TS，逻辑一字不改） |
