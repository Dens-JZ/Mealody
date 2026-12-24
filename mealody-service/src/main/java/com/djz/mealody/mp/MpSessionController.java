package com.djz.mealody.mp;

import com.djz.mealody.common.Result;
import com.djz.mealody.mp.dto.MeVO;
import com.djz.mealody.mp.dto.PrefsSaveReq;
import com.djz.mealody.mp.dto.PrefsVO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序「我的」相关接口（09 §6.2）：
 * GET /api/mp/me → prefs + onboardingDone；PUT /api/mp/me/prefs → 整份覆盖保存。
 * userId 由 MpAuthInterceptor 校验 token 后放入请求属性。
 */
@RestController
@RequestMapping("/api/mp")
@RequiredArgsConstructor
public class MpSessionController {

    private final MpPrefsService mpPrefsService;

    @GetMapping("/me")
    public Result<MeVO> me(HttpServletRequest req) {
        return Result.ok(mpPrefsService.me(mpUserId(req)));
    }

    @PutMapping("/me/prefs")
    public Result<PrefsVO> savePrefs(HttpServletRequest req, @RequestBody PrefsSaveReq body) {
        return Result.ok(mpPrefsService.savePrefs(mpUserId(req), body));
    }

    /** 清除账号业务数据：prefs + 全部桌；不删 mp_user，之后 onboardingDone=false（09 §6.2） */
    @DeleteMapping("/me/data")
    public Result<Void> clearData(HttpServletRequest req) {
        mpPrefsService.clearData(mpUserId(req));
        return Result.ok(null);
    }

    private Long mpUserId(HttpServletRequest req) {
        return (Long) req.getAttribute("mpUserId");
    }
}
