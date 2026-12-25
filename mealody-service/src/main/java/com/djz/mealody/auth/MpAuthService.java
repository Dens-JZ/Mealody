package com.djz.mealody.auth;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.djz.mealody.common.BizException;
import com.djz.mealody.common.ErrorCode;
import com.djz.mealody.mp.entity.MpUser;
import com.djz.mealody.mp.mapper.MpUserMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

/**
 * 小程序微信登录（09 §5.1、03 §6.2）：
 * code → 微信 jscode2session 换 openid → 无用户则注册 → 签发不透明 token 存 Redis 30 天。
 * Redis 键约定（03 §6.4）：mealody:mp:token:{token} → userId。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MpAuthService {

    public static final Duration TOKEN_TTL = Duration.ofDays(30);

    private final MpUserMapper mpUserMapper;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    @Value("${wechat.appid:}")
    private String appid;

    @Value("${wechat.appsecret:}")
    private String appsecret;

    /** 开发期模拟登录开关，默认关闭（09 §5.1） */
    @Value("${wechat.mock-enabled:false}")
    private boolean mockEnabled;

    private final RestClient restClient = RestClient.create();

    public Map<String, Object> login(String code, String mockOpenid) {
        String openid;
        if (mockEnabled && mockOpenid != null && !mockOpenid.isBlank()) {
            // 仅本机开发：跳过微信换 openid，直接用传入的测试 openid
            openid = mockOpenid.trim();
            log.info("小程序登录（开发期模拟登录开关开启）：使用 mockOpenid={}", mask(openid));
        } else {
            if (code == null || code.isBlank()) {
                throw new BizException(ErrorCode.PARAM_INVALID, "缺少登录凭证 code");
            }
            openid = exchangeOpenid(code);
        }

        MpUser user = findByOpenid(openid);
        if (user == null) {
            MpUser created = new MpUser();
            created.setOpenid(openid);
            try {
                mpUserMapper.insert(created);
                user = created;
                log.info("小程序新用户注册（首次登录自动创建）：userId={}, openid={}", user.getId(), mask(openid));
            } catch (DuplicateKeyException e) {
                // 并发下唯一键兜底：别人刚插入了同一 openid
                user = findByOpenid(openid);
                if (user == null) {
                    throw new BizException(ErrorCode.SERVER_ERROR, "创建用户失败");
                }
            }
        }

        String token = UUID.randomUUID().toString().replace("-", "");
        redis.opsForValue().set(tokenKey(token), String.valueOf(user.getId()), TOKEN_TTL);
        log.info("小程序登录成功：userId={}, token={}..., Redis TTL=30天", user.getId(), token.substring(0, 8));
        return Map.of("token", token, "expiresIn", TOKEN_TTL.toSeconds());
    }

    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            redis.delete(tokenKey(token));
            log.info("小程序退出登录：已删除 Redis token，token={}...", token.substring(0, Math.min(8, token.length())));
        }
    }

    /** 日志脱敏：openid / token 只保留前 6~8 位 */
    private static String mask(String s) {
        if (s == null || s.length() <= 6) {
            return "***";
        }
        return s.substring(0, 6) + "***";
    }

    public static String tokenKey(String token) {
        return "mealody:mp:token:" + token;
    }

    private MpUser findByOpenid(String openid) {
        return mpUserMapper.selectOne(new LambdaQueryWrapper<MpUser>().eq(MpUser::getOpenid, openid));
    }

    /** 调微信 jscode2session 换 openid；AppId/AppSecret 只从服务端环境变量读 */
    private String exchangeOpenid(String code) {
        if (appid == null || appid.isBlank() || appsecret == null || appsecret.isBlank()) {
            throw new BizException(ErrorCode.SERVER_ERROR, "微信登录未配置：缺少 WECHAT_APPID / WECHAT_APPSECRET");
        }
        // 微信 jscode2session 的响应头是 Content-Type: text/plain，不是 application/json，
        // 不能直接按 Map 反序列化（没有匹配的 HttpMessageConverter）；先读 String 再自己解析 JSON
        String raw;
        try {
            raw = restClient.get()
                    .uri("https://api.weixin.qq.com/sns/jscode2session?appid={appid}&secret={secret}&js_code={code}&grant_type=authorization_code",
                            appid, appsecret, code)
                    .retrieve()
                    .body(String.class);
        } catch (Exception e) {
            throw new BizException(ErrorCode.SERVER_ERROR, "调用微信登录接口失败：" + e.getMessage());
        }
        if (raw == null || raw.isBlank()) {
            throw new BizException(ErrorCode.SERVER_ERROR, "微信登录接口无响应");
        }
        Map<String, Object> resp;
        try {
            resp = objectMapper.readValue(raw, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new BizException(ErrorCode.SERVER_ERROR, "微信登录响应解析失败：" + e.getMessage());
        }
        Object openid = resp.get("openid");
        if (openid == null || openid.toString().isBlank()) {
            Object errmsg = resp.getOrDefault("errmsg", "未知错误");
            Object errcode = resp.get("errcode");
            throw new BizException(ErrorCode.UNAUTHORIZED,
                    "微信登录失败：" + errmsg + (errcode == null ? "" : "（" + errcode + "）"));
        }
        return openid.toString();
    }
}
