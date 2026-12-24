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

    /** 当前会话信息（09 §七）：登录名由拦截器从 Redis Session 值取出 */
    @GetMapping("/me")
    public Result<Map<String, Object>> me(HttpServletRequest req) {
        return Result.ok(Map.of("username", req.getAttribute("adminUsername")));
    }
}
