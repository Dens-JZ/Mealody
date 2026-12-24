package com.djz.mealody.auth;

import com.djz.mealody.common.ErrorCode;
import com.djz.mealody.common.Result;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 后台接口拦截器
 */
@Component
@RequiredArgsConstructor
public class AdminAuthInterceptor implements HandlerInterceptor{

    /** Session id 的 Cookie 名，前后端约定一致 */
    public static final String SESSION_COOKIE = "MEALODY_ADMIN_SESSION";

    private final StringRedisTemplate redis;

    private final ObjectMapper objectMapper;


    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse resp, Object handler) throws Exception {
        String sid = resolveSessionId(req);
        // 03 §6.4 的键约定：mealody:admin:session:{id}，值为登录名
        String username = sid == null ? null : redis.opsForValue().get("mealody:admin:session:" + sid);
        if (username != null && !username.isBlank()) {
            req.setAttribute("adminSessionId", sid);       // 放行时把身份留给后续接口
            req.setAttribute("adminUsername", username);
            return true;
        }
        // 关键：拦截器拒绝请求不走 @RestControllerAdvice，JSON 得自己手写进响应
        resp.setStatus(ErrorCode.UNAUTHORIZED.getHttpStatus());
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(objectMapper.writeValueAsString(Result.fail(ErrorCode.UNAUTHORIZED)));
        return false;   // 返回 false = 请求到此为止，Controller 不会被执行
    }

    /** 优先 Cookie（09 §5.2），开发期跨端口允许 Authorization: Bearer 头兜底 */
    private String resolveSessionId(HttpServletRequest req) {
        Cookie[] cookies = req.getCookies();
        if (cookies != null) {
            for (Cookie c : cookies) {
                if (SESSION_COOKIE.equals(c.getName()) && !c.getValue().isBlank()) {
                    return c.getValue();
                }
            }
        }
        String auth = req.getHeader("Authorization");
        return auth != null && auth.startsWith("Bearer ") ? auth.substring(7) : null;
    }
}
