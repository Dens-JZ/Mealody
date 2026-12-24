package com.djz.mealody.mp;

import com.djz.mealody.auth.MpAuthService;
import com.djz.mealody.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 小程序当前会话（09 §5.1）：与后台 /api/admin/me 对称 */
@RestController
@RequestMapping("/api/mp")
@RequiredArgsConstructor
public class MpSessionController {

    private final MpAuthService mpAuthService;

    /** 当前登录用户信息；userId 由 MpAuthInterceptor 校验 token 后放入请求属性 */
    @GetMapping("/me")
    public Result<Map<String, Object>> me(HttpServletRequest req) {
        Object userId = req.getAttribute("mpUserId");
        return Result.ok(mpAuthService.profile(userId == null ? null : (Long) userId));
    }
}
