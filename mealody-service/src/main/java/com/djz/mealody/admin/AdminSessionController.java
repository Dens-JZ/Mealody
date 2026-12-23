package com.djz.mealody.admin;


import com.djz.mealody.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminSessionController {

    /** M1.2 只要证明"门卫在"；M2.1 登录后再返回真实账号信息 */
    @GetMapping("/me")
    public Result<Map<String, Object>> me(HttpServletRequest req) {
        return Result.ok(Map.of("sessionId", req.getAttribute("adminSessionId")));
    }
}
