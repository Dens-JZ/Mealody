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
 * 小程序接口门卫（09 §5.1）：/api/mp/** 除登录接口外都要 Bearer token。
 * 校验通过后把 userId / token 放进请求属性，供后续接口取用。
 */
@Component
@RequiredArgsConstructor
public class MpAuthInterceptor implements HandlerInterceptor {

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse resp, Object handler) throws Exception {
        String token = resolveToken(req);
        String userId = token == null ? null : redis.opsForValue().get(MpAuthService.tokenKey(token));
        if (userId != null && !userId.isBlank()) {
            req.setAttribute("mpUserId", Long.valueOf(userId));
            req.setAttribute("mpToken", token);
            return true;
        }
        // 拦截器拒绝不走 @RestControllerAdvice，JSON 自行写入响应
        resp.setStatus(ErrorCode.UNAUTHORIZED.getHttpStatus());
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(objectMapper.writeValueAsString(Result.fail(ErrorCode.UNAUTHORIZED)));
        return false;
    }

    /** 小程序只用 Authorization: Bearer <token>（09 §5.1） */
    private String resolveToken(HttpServletRequest req) {
        String auth = req.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            return null;
        }
        String token = auth.substring(7).trim();
        return token.isEmpty() ? null : token;
    }
}
