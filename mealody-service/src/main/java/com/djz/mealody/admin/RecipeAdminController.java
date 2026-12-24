package com.djz.mealody.admin;

import com.djz.mealody.common.PageResult;
import com.djz.mealody.common.Result;
import com.djz.mealody.recipe.RecipeService;
import com.djz.mealody.recipe.dto.RecipeBatchReq;
import com.djz.mealody.recipe.dto.RecipeListItem;
import com.djz.mealody.recipe.dto.RecipeSaveReq;
import com.djz.mealody.recipe.dto.RecipeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 后台菜谱接口（09 §七） */
@RestController
@RequestMapping("/api/admin/recipes")
@RequiredArgsConstructor
public class RecipeAdminController {

    private final RecipeService recipeService;

    /** 列表：可按 status / cuisine / 关键词 q 筛选，默认分页 page=1 size=20 */
    @GetMapping
    public Result<PageResult<RecipeListItem>> list(@RequestParam(required = false) String status,
                                                   @RequestParam(required = false) String cuisine,
                                                   @RequestParam(required = false) String q,
                                                   @RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "20") int size) {
        return Result.ok(recipeService.list(status, cuisine, q, page, size));
    }

    @PostMapping
    public Result<RecipeVO> create(@RequestBody RecipeSaveReq req) {
        return Result.ok(recipeService.create(req));
    }

    @GetMapping("/{id}")
    public Result<RecipeVO> get(@PathVariable Long id) {
        return Result.ok(recipeService.get(id));
    }

    @PutMapping("/{id}")
    public Result<RecipeVO> update(@PathVariable Long id, @RequestBody RecipeSaveReq req) {
        return Result.ok(recipeService.update(id, req));
    }

    @PostMapping("/{id}/publish")
    public Result<RecipeVO> publish(@PathVariable Long id) {
        return Result.ok(recipeService.publish(id));
    }

    @PostMapping("/{id}/unpublish")
    public Result<RecipeVO> unpublish(@PathVariable Long id) {
        return Result.ok(recipeService.unpublish(id));
    }

    @PostMapping("/unpublish-batch")
    public Result<Integer> unpublishBatch(@RequestBody RecipeBatchReq req) {
        return Result.ok(recipeService.unpublishBatch(req == null ? null : req.ids()));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        recipeService.delete(id);
        return Result.ok(null);
    }
}
