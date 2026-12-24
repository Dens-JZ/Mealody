package com.djz.mealody.admin;

import com.djz.mealody.auth.AdminAuthInterceptor;
import com.djz.mealody.auth.AdminAuthService;
import com.djz.mealody.common.BizException;
import com.djz.mealody.common.ErrorCode;
import com.djz.mealody.common.Result;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 后台登录 / 退出（09 §5.2、§七） */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody(required = false) Map<String, String> body,
                                             HttpServletResponse resp) {
        String username = body == null ? null : body.get("username");
        String password = body == null ? null : body.get("password");
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请输入账号和密码");
        }

        String sid = adminAuthService.login(username.trim(), password);

        // 优先 HttpOnly Cookie；开发期跨端口时前端也可用 Authorization 头（拦截器已支持）
        Cookie cookie = new Cookie(AdminAuthInterceptor.SESSION_COOKIE, sid);
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge((int) AdminAuthService.SESSION_TTL.toSeconds());
        resp.addCookie(cookie);

        return Result.ok(Map.of(
                "username", username.trim(),
                "expiresIn", AdminAuthService.SESSION_TTL.toSeconds()
        ));
    }

    /** 退出：删 Redis 键 + 让 Cookie 立刻过期。本接口受拦截器保护，未登录调用直接 401 */
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest req, HttpServletResponse resp) {
        Object sid = req.getAttribute("adminSessionId");
        adminAuthService.logout(sid == null ? null : sid.toString());

        Cookie expire = new Cookie(AdminAuthInterceptor.SESSION_COOKIE, "");
        expire.setHttpOnly(true);
        expire.setPath("/");
        expire.setMaxAge(0);
        resp.addCookie(expire);

        return Result.ok(null);
    }
}
