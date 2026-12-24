package com.djz.mealody.mp;

import com.djz.mealody.common.Result;
import com.djz.mealody.mp.dto.RecommendVO;
import com.djz.mealody.mp.dto.SwapReq;
import com.djz.mealody.recipe.dto.RecipeVO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序推荐 / 换菜接口（14-推荐算法 §一）。
 * 都要小程序 token；userId 由 MpAuthInterceptor 放入请求属性。
 */
@RestController
@RequestMapping("/api/mp/recommend")
@RequiredArgsConstructor
public class MpRecommendController {

    private final MpRecommendService recommendService;

    /** 生成一桌：返回 recommendId、菜列表、avoidWarning */
    @PostMapping
    public Result<RecommendVO> recommend(HttpServletRequest req) {
        Long userId = (Long) req.getAttribute("mpUserId");
        return Result.ok(recommendService.recommend(userId));
    }

    /** 换一道：data 为新的菜；data 为 null 表示「暂时没有其他合适的选择」 */
    @PostMapping("/swap")
    public Result<RecipeVO> swap(HttpServletRequest req, @RequestBody SwapReq body) {
        Long userId = (Long) req.getAttribute("mpUserId");
        return Result.ok(recommendService.swap(userId, body));
    }
}
