package com.djz.mealody.recipe;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.djz.mealody.common.BizException;
import com.djz.mealody.common.ErrorCode;
import com.djz.mealody.common.PageResult;
import com.djz.mealody.content.ContentVersionService;
import com.djz.mealody.dict.entity.DictItem;
import com.djz.mealody.dict.mapper.DictItemMapper;
import com.djz.mealody.recipe.dto.Ingredient;
import com.djz.mealody.recipe.dto.RecipeListItem;
import com.djz.mealody.recipe.dto.RecipeSaveReq;
import com.djz.mealody.recipe.dto.RecipeVO;
import com.djz.mealody.recipe.entity.Recipe;
import com.djz.mealody.recipe.mapper.RecipeMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * 后台菜谱管理（10 §4.2/4.3、09 §七）：
 * 列表 / 详情 / 新建 / 保存 / 上架 / 下架 / 批量下架 / 软删。
 * 对已上架内容或在架状态发生变化的写入，触发 content_version +1 与缓存失效。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecipeService {

    private static final Set<String> GROUPS = Set.of("肉蛋水产", "蔬菜豆品", "调料辅料");
    private static final String ST_DRAFT = "draft";
    private static final String ST_PUBLISHED = "published";
    private static final String ST_UNPUBLISHED = "unpublished";

    private final RecipeMapper recipeMapper;
    private final DictItemMapper dictItemMapper;
    private final ObjectMapper objectMapper;
    private final ContentVersionService contentVersionService;

    public PageResult<RecipeListItem> list(String status, String cuisine, String q, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = size <= 0 ? 20 : Math.min(size, 100);

        LambdaQueryWrapper<Recipe> wrapper = new LambdaQueryWrapper<Recipe>()
                .isNull(Recipe::getDeletedAt)
                .eq(notBlank(status), Recipe::getStatus, status)
                .eq(notBlank(cuisine), Recipe::getCuisineCode, cuisine)
                .and(notBlank(q), w -> w.like(Recipe::getName, q).or().like(Recipe::getIntro, q))
                .orderByDesc(Recipe::getUpdatedAt)
                .orderByDesc(Recipe::getId);

        Page<Recipe> p = recipeMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        List<RecipeListItem> rows = p.getRecords().stream().map(this::toListItem).toList();
        return new PageResult<>(p.getTotal(), safePage, safeSize, rows);
    }

    public RecipeVO get(Long id) {
        return toVO(requireAlive(id));
    }

    public RecipeVO create(RecipeSaveReq req) {
        validateBasic(req);
        Recipe r = new Recipe();
        applyReq(r, req);
        r.setStatus(ST_DRAFT);
        if (r.getSortWeight() == null) {
            r.setSortWeight(0);
        }
        if (r.getSource() == null || r.getSource().isBlank()) {
            r.setSource("原创");
        }
        r.setVersion(0);
        recipeMapper.insert(r);
        log.info("新建菜谱 id={} name={}（草稿）", r.getId(), r.getName());
        return get(r.getId());
    }

    /** 保存内容，不改状态；若当前已上架，属于对线上内容的修改，需递增版本 */
    public RecipeVO update(Long id, RecipeSaveReq req) {
        Recipe r = requireAlive(id);
        validateBasic(req);
        applyReq(r, req);
        recipeMapper.updateById(r);
        if (ST_PUBLISHED.equals(r.getStatus())) {
            contentVersionService.bumpAndEvict();
        }
        log.info("保存菜谱 id={} name={}（当前状态 {}）", id, r.getName(), r.getStatus());
        return get(id);
    }

    /** 上架：校验必填（09 §七：name、cuisine_code、cover_image_url、≥1 食材、≥1 步骤） */
    public RecipeVO publish(Long id) {
        Recipe r = requireAlive(id);

        if (isBlank(r.getName())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "上架前请填写菜名");
        }
        if (isBlank(r.getCuisineCode())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "上架前请选择菜系");
        }
        if (isBlank(r.getCoverImageUrl())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "上架前请填写封面图 URL");
        }
        if (parseIngredients(r.getIngredients()).isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "上架前至少填写 1 个食材");
        }
        if (parseStrings(r.getSteps()).isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "上架前至少填写 1 个步骤");
        }

        r.setStatus(ST_PUBLISHED);
        recipeMapper.updateById(r);
        contentVersionService.bumpAndEvict();
        log.info("菜谱上架 id={} name={}", r.getId(), r.getName());
        return get(id);
    }

    public RecipeVO unpublish(Long id) {
        Recipe r = requireAlive(id);
        if (!ST_PUBLISHED.equals(r.getStatus())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "当前菜谱不是已上架状态");
        }
        r.setStatus(ST_UNPUBLISHED);
        recipeMapper.updateById(r);
        contentVersionService.bumpAndEvict();
        log.info("菜谱下架 id={} name={}", r.getId(), r.getName());
        return get(id);
    }

    /** 批量下架：只处理已上架且未删的行，返回实际下架条数 */
    public int unpublishBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请选择要下架的菜谱");
        }
        int n = recipeMapper.update(null, new LambdaUpdateWrapper<Recipe>()
                .in(Recipe::getId, ids)
                .isNull(Recipe::getDeletedAt)
                .eq(Recipe::getStatus, ST_PUBLISHED)
                .set(Recipe::getStatus, ST_UNPUBLISHED));
        if (n > 0) {
            contentVersionService.bumpAndEvict();
            log.info("菜谱批量下架 {} 条：ids={}", n, ids);
        }
        return n;
    }

    /** 软删，不物理删除；若删除的是已上架菜谱，线上内容减少，需递增版本 */
    public void delete(Long id) {
        Recipe r = requireAlive(id);
        boolean wasPublished = ST_PUBLISHED.equals(r.getStatus());
        r.setDeletedAt(LocalDateTime.now());
        recipeMapper.updateById(r);
        if (wasPublished) {
            contentVersionService.bumpAndEvict();
        }
        log.info("菜谱软删 id={} name={}（软删前已上架={}）", r.getId(), r.getName(), wasPublished);
    }

    // ---------- 内部工具 ----------

    private Recipe requireAlive(Long id) {
        Recipe r = recipeMapper.selectById(id);
        if (r == null || r.getDeletedAt() != null) {
            throw new BizException(ErrorCode.NOT_FOUND, "菜谱不存在");
        }
        return r;
    }

    private void validateBasic(RecipeSaveReq req) {
        if (req == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请求体不能为空");
        }
        if (isBlank(req.name()) || req.name().trim().length() > 64) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请填写菜名（不超过 64 字）");
        }
        if (isBlank(req.cuisineCode()) || !dictExists("cuisine", req.cuisineCode())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "菜系不存在或已停用");
        }
        if (isBlank(req.dishType()) || !dictExists("dish_category", req.dishType())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "菜品类型不存在或已停用");
        }
        if (req.minutes() != null && req.minutes() < 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "耗时不能为负数");
        }
        if (req.ingredients() != null) {
            for (Ingredient ing : req.ingredients()) {
                if (ing == null || isBlank(ing.name())) {
                    throw new BizException(ErrorCode.PARAM_INVALID, "食材名称不能为空");
                }
                if (ing.group() == null || !GROUPS.contains(ing.group())) {
                    throw new BizException(ErrorCode.PARAM_INVALID, "食材分组只能是：肉蛋水产 / 蔬菜豆品 / 调料辅料");
                }
            }
        }
        if (req.steps() != null) {
            for (String step : req.steps()) {
                if (isBlank(step)) {
                    throw new BizException(ErrorCode.PARAM_INVALID, "步骤内容不能为空");
                }
            }
        }
    }

    private void applyReq(Recipe r, RecipeSaveReq req) {
        r.setName(req.name().trim());
        r.setCuisineCode(req.cuisineCode());
        r.setDishType(req.dishType());
        r.setMinutes(req.minutes());
        r.setDifficulty(req.difficulty());
        r.setIntro(req.intro());
        r.setCoverImageUrl(req.coverImageUrl());
        r.setEmoji(req.emoji());
        r.setIngredients(toJson(req.ingredients() == null ? List.of() : req.ingredients()));
        r.setSteps(toJson(req.steps() == null ? List.of() : req.steps()));
        r.setTips(req.tips());
        r.setPairing(req.pairing());
        r.setTasteTags(toJson(req.tasteTags() == null ? List.of() : req.tasteTags()));
        r.setHealthTags(toJson(req.healthTags() == null ? List.of() : req.healthTags()));
        r.setAvoidTags(toJson(req.avoidTags() == null ? List.of() : req.avoidTags()));
        if (req.sortWeight() != null) {
            r.setSortWeight(req.sortWeight());
        }
        if (!isBlank(req.source())) {
            r.setSource(req.source());
        }
    }

    private RecipeVO toVO(Recipe r) {
        return new RecipeVO(
                r.getId(), r.getName(), r.getCuisineCode(), r.getDishType(),
                r.getMinutes(), r.getDifficulty(), r.getIntro(), r.getCoverImageUrl(), r.getEmoji(),
                parseIngredients(r.getIngredients()), parseStrings(r.getSteps()),
                r.getTips(), r.getPairing(),
                parseStrings(r.getTasteTags()), parseStrings(r.getHealthTags()), parseStrings(r.getAvoidTags()),
                r.getStatus(), r.getSortWeight(), r.getSource(),
                r.getCreatedAt(), r.getUpdatedAt());
    }

    private RecipeListItem toListItem(Recipe r) {
        return new RecipeListItem(
                r.getId(), r.getName(), r.getCuisineCode(), r.getDishType(),
                r.getCoverImageUrl(), r.getEmoji(), r.getStatus(), r.getUpdatedAt());
    }

    private boolean dictExists(String type, String code) {
        Long c = dictItemMapper.selectCount(new LambdaQueryWrapper<DictItem>()
                .eq(DictItem::getType, type)
                .eq(DictItem::getCode, code)
                .eq(DictItem::getEnabled, true));
        return c != null && c > 0;
    }

    private String toJson(Object o) {
        try {
            return objectMapper.writeValueAsString(o);
        } catch (Exception e) {
            throw new BizException(ErrorCode.SERVER_ERROR, "数据序列化失败");
        }
    }

    private List<String> parseStrings(String json) {
        if (isBlank(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<Ingredient> parseIngredients(String json) {
        if (isBlank(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<Ingredient>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
