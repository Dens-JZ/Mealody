package com.djz.mealody.mp;

import com.djz.mealody.common.Result;
import com.djz.mealody.mp.dto.MpBootstrapVO;
import com.djz.mealody.mp.dto.MpNoticeVO;
import com.djz.mealody.mp.dto.MpPostVO;
import com.djz.mealody.recipe.dto.RecipeVO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序内容只读接口（09 §6.1）。
 * 全部在 /api/mp/** 下，受 MpAuthInterceptor 保护：必须带小程序 token 才能拉内容。
 */
@RestController
@RequestMapping("/api/mp")
@RequiredArgsConstructor
public class MpContentController {

    private final MpContentService mpContentService;

    /** 一次返回 contentVersion、四类字典、轮播、公告摘要 */
    @GetMapping("/bootstrap")
    public Result<MpBootstrapVO> bootstrap() {
        return Result.ok(mpContentService.bootstrap());
    }

    /** 上架菜谱列表；可按 cuisine / dishType / taste / q 筛选，返回当前筛选下全部上架菜 */
    @GetMapping("/recipes")
    public Result<List<RecipeVO>> recipes(@RequestParam(required = false) String cuisine,
                                          @RequestParam(required = false) String dishType,
                                          @RequestParam(required = false) String taste,
                                          @RequestParam(required = false) String q) {
        return Result.ok(mpContentService.recipes(cuisine, dishType, taste, q));
    }

    @GetMapping("/recipes/{id}")
    public Result<RecipeVO> recipeDetail(HttpServletRequest req, @PathVariable Long id) {
        Long userId = (Long) req.getAttribute("mpUserId");
        return Result.ok(mpContentService.recipeDetail(userId, id));
    }

    /** 帖子详情（仅已发布）：Markdown 源文 + relatedRecipes 摘要列表 */
    @GetMapping("/posts/{id}")
    public Result<MpPostVO> postDetail(@PathVariable Long id) {
        return Result.ok(mpContentService.postDetail(id));
    }

    /** 当前生效公告完整列表 */
    @GetMapping("/notices")
    public Result<List<MpNoticeVO>> notices() {
        return Result.ok(mpContentService.notices());
    }
}
