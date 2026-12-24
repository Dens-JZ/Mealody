package com.djz.mealody.mp;

import com.djz.mealody.auth.MpAuthService;
import com.djz.mealody.common.Result;
import com.djz.mealody.mp.dto.WxLoginReq;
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

    /** 用 uni.login 的 code 换 token；返回 { token, expiresIn } */
    @PostMapping("/wechat")
    public Result<Map<String, Object>> wechat(@RequestBody(required = false) WxLoginReq req) {
        return Result.ok(mpAuthService.login(
                req == null ? null : req.code(),
                req == null ? null : req.mockOpenid()));
    }

    /** 退出：删 Redis 中该 token（本接口受小程序门卫保护，需带有效 token） */
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest req) {
        Object token = req.getAttribute("mpToken");
        mpAuthService.logout(token == null ? null : token.toString());
        return Result.ok(null);
    }
}
