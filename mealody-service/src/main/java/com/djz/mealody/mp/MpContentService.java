package com.djz.mealody.mp;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.djz.mealody.common.BizException;
import com.djz.mealody.common.ErrorCode;
import com.djz.mealody.content.entity.ContentMeta;
import com.djz.mealody.content.mapper.ContentMetaMapper;
import com.djz.mealody.dict.entity.DictItem;
import com.djz.mealody.dict.mapper.DictItemMapper;
import com.djz.mealody.mp.dto.MpBootstrapVO;
import com.djz.mealody.mp.dto.MpCarouselVO;
import com.djz.mealody.mp.dto.MpDictItemVO;
import com.djz.mealody.mp.dto.MpNoticeSummaryVO;
import com.djz.mealody.mp.dto.MpNoticeVO;
import com.djz.mealody.mp.dto.MpPostVO;
import com.djz.mealody.mp.dto.RelatedRecipeVO;
import com.djz.mealody.mp.entity.MpUserTable;
import com.djz.mealody.mp.mapper.MpUserTableMapper;
import com.djz.mealody.notice.entity.Notice;
import com.djz.mealody.notice.mapper.NoticeMapper;
import com.djz.mealody.post.entity.CarouselSlot;
import com.djz.mealody.post.entity.Post;
import com.djz.mealody.post.mapper.CarouselSlotMapper;
import com.djz.mealody.post.mapper.PostMapper;
import com.djz.mealody.recipe.RecipeAssembler;
import com.djz.mealody.recipe.dto.Ingredient;
import com.djz.mealody.recipe.dto.RecipeVO;
import com.djz.mealody.recipe.entity.Recipe;
import com.djz.mealody.recipe.mapper.RecipeMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 小程序内容只读接口（09 §6.1）：
 * bootstrap 走 Redis 缓存（mealody:bootstrap / mealody:dict），未命中回源 MySQL 并回填；
 * Redis 不可用时回源 MySQL 并打错误日志（03 §5.6 / 09 §八）。
 * 缓存失效由后台写操作里的 ContentVersionService 统一删除。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MpContentService {

    private static final String KEY_BOOTSTRAP = "mealody:bootstrap";
    private static final String KEY_DICT = "mealody:dict";
    private static final List<String> DICT_TYPES = List.of("cuisine", "dish_category", "taste", "avoid");
    private static final int NOTICE_SUMMARY_LIMIT = 5;
    private static final int NOTICE_SUMMARY_LEN = 30;

    private final ContentMetaMapper contentMetaMapper;
    private final DictItemMapper dictItemMapper;
    private final CarouselSlotMapper carouselSlotMapper;
    private final PostMapper postMapper;
    private final NoticeMapper noticeMapper;
    private final RecipeMapper recipeMapper;
    private final MpUserTableMapper tableMapper;
    private final RecipeAssembler assembler;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    // ---------- 1. bootstrap ----------

    public MpBootstrapVO bootstrap() {
        MpBootstrapVO cached = readCache(KEY_BOOTSTRAP, new TypeReference<MpBootstrapVO>() {});
        if (cached != null) {
            log.debug("bootstrap 命中 Redis 缓存（contentVersion={}）", cached.contentVersion());
            return cached;
        }
        ContentMeta meta = contentMetaMapper.selectById(1L);
        long version = (meta == null || meta.getContentVersion() == null) ? 1L : meta.getContentVersion();

        MpBootstrapVO vo = new MpBootstrapVO(
                version,
                loadDicts(),
                loadCarousel(),
                loadNoticeSummaries()
        );
        writeCache(KEY_BOOTSTRAP, vo);
        log.info("bootstrap 回源 MySQL 并回填缓存：contentVersion={}，字典 {} 组，轮播 {} 条，公告摘要 {} 条",
                version, vo.dicts().size(), vo.carousel().size(), vo.notices().size());
        return vo;
    }

    /** 字典只返回 enabled=true 的项，四类都给出键（可能为空数组） */
    private Map<String, List<MpDictItemVO>> loadDicts() {
        Map<String, List<MpDictItemVO>> cached = readCache(KEY_DICT, new TypeReference<Map<String, List<MpDictItemVO>>>() {});
        if (cached != null) {
            return cached;
        }
        List<DictItem> items = dictItemMapper.selectList(new LambdaQueryWrapper<DictItem>()
                .eq(DictItem::getEnabled, true)
                .orderByAsc(DictItem::getType, DictItem::getSort, DictItem::getId));
        Map<String, List<MpDictItemVO>> dicts = new LinkedHashMap<>();
        for (String type : DICT_TYPES) {
            dicts.put(type, new ArrayList<>());
        }
        for (DictItem it : items) {
            List<MpDictItemVO> list = dicts.get(it.getType());
            if (list != null) {
                list.add(new MpDictItemVO(it.getCode(), it.getName()));
            }
        }
        writeCache(KEY_DICT, dicts);
        return dicts;
    }

    /** 轮播：只出启用的槽位，且绑定帖子必须已发布未删；展示字段取帖子 */
    private List<MpCarouselVO> loadCarousel() {
        List<CarouselSlot> slots = carouselSlotMapper.selectList(new LambdaQueryWrapper<CarouselSlot>()
                .eq(CarouselSlot::getEnabled, true)
                .orderByAsc(CarouselSlot::getSort, CarouselSlot::getId));
        List<MpCarouselVO> out = new ArrayList<>();
        for (CarouselSlot s : slots) {
            Post p = postMapper.selectById(s.getPostId());
            if (p == null || p.getDeletedAt() != null || !"published".equals(p.getStatus())) {
                continue;
            }
            out.add(new MpCarouselVO(p.getId(), p.getEmoji(), p.getColumnName(), p.getTitle(), p.getSubtitle()));
        }
        return out;
    }

    /**
     * 公告摘要列表
     * @return
     */
    private List<MpNoticeSummaryVO> loadNoticeSummaries() {
        List<Notice> notices = effectiveNotices();
        return notices.stream().limit(NOTICE_SUMMARY_LIMIT).map(n -> {
            String body = n.getBody() == null ? "" : n.getBody();
            String summary = body.length() > NOTICE_SUMMARY_LEN ? body.substring(0, NOTICE_SUMMARY_LEN) + "…" : body;
            return new MpNoticeSummaryVO(n.getId(), n.getTitle(), summary, n.getPinned(), toOffset(n.getPublishedAt()));
        }).toList();
    }

    // ---------- 2. 公告完整列表 ----------

    public List<MpNoticeVO> notices() {
        return effectiveNotices().stream().map(n -> new MpNoticeVO(
                n.getId(), n.getTitle(), n.getBody(), n.getPinned(),
                toOffset(n.getPublishedAt()), toOffset(n.getStartAt()), toOffset(n.getEndAt())
        )).toList();
    }

    /** 生效中公告：启用 + 在生效期内，置顶优先、展示日期倒序 */
    private List<Notice> effectiveNotices() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        return noticeMapper.selectList(new LambdaQueryWrapper<Notice>()
                .eq(Notice::getEnabled, true)
                .and(w -> w.isNull(Notice::getStartAt).or().le(Notice::getStartAt, now))
                .and(w -> w.isNull(Notice::getEndAt).or().ge(Notice::getEndAt, now))
                .orderByDesc(Notice::getPinned)
                .orderByDesc(Notice::getPublishedAt)
                .orderByDesc(Notice::getId));
    }

    // ---------- 3. 食谱库 ----------

    /** 上架菜谱列表：可按 cuisine / dishType / taste / q 组合筛选（09 §6.1） */
    public List<RecipeVO> recipes(String cuisine, String dishType, String taste, String q) {
        LambdaQueryWrapper<Recipe> wrapper = new LambdaQueryWrapper<Recipe>()
                .isNull(Recipe::getDeletedAt)
                .eq(Recipe::getStatus, "published")
                // AC-04：字典停用的菜系 / 类型，其菜谱不出现在小程序列表
                .inSql(Recipe::getCuisineCode, "SELECT code FROM dict_item WHERE type = 'cuisine' AND enabled = 1")
                .inSql(Recipe::getDishType, "SELECT code FROM dict_item WHERE type = 'dish_category' AND enabled = 1")
                .eq(notBlank(cuisine), Recipe::getCuisineCode, cuisine)
                .eq(notBlank(dishType), Recipe::getDishType, dishType);
        if (notBlank(taste)) {
            // taste_tags 是 JSON 数组，按元素包含筛选
            wrapper.apply("JSON_CONTAINS(taste_tags, JSON_QUOTE({0}))", taste);
        }
        if (notBlank(q)) {
            wrapper.and(w -> w.like(Recipe::getName, q)
                    .or().like(Recipe::getIntro, q)
                    .or().like(Recipe::getIngredients, q)
                    .or().like(Recipe::getTasteTags, q));
        }
        wrapper.orderByDesc(Recipe::getSortWeight).orderByDesc(Recipe::getId);
        List<Recipe> found = recipeMapper.selectList(wrapper);
        log.debug("小程序菜谱列表查询：cuisine={} dishType={} taste={} q={} → {} 条", cuisine, dishType, taste, q, found.size());
        return found.stream().map(this::toRecipeVO).toList();
    }

    /**
     * 菜谱详情（09 §6.1）：已发布未删的菜可取；
     * 已下架 / 软删的菜，若出现在当前用户自己的桌里（今天或历史），仍返回展示字段并带 status（AC-13）。
     */
    public RecipeVO recipeDetail(Long userId, Long id) {
        Recipe r = recipeMapper.selectById(id);
        if (r == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "菜谱不存在或已下架");
        }
        boolean visibleNow = r.getDeletedAt() == null && "published".equals(r.getStatus());
        if (visibleNow || isInUserTables(userId, id)) {
            return toRecipeVO(r);
        }
        throw new BizException(ErrorCode.NOT_FOUND, "菜谱不存在或已下架");
    }

    /** 该菜谱是否出现在当前用户的任何桌里（含历史下架菜展示兜底） */
    private boolean isInUserTables(Long userId, Long recipeId) {
        if (userId == null) {
            return false;
        }
        List<MpUserTable> tables = tableMapper.selectList(new LambdaQueryWrapper<MpUserTable>()
                .eq(MpUserTable::getUserId, userId));
        for (MpUserTable t : tables) {
            if (assembler.parseIds(t.getRecipeIds()).contains(recipeId)) {
                return true;
            }
        }
        return false;
    }

    // ---------- 4. 帖子详情 ----------

    /** 仅已发布帖子；正文 Markdown 源文 + relatedRecipes 摘要（仅仍在上架的菜） */
    public MpPostVO postDetail(Long id) {
        Post p = postMapper.selectById(id);
        if (p == null || p.getDeletedAt() != null || !"published".equals(p.getStatus())) {
            throw new BizException(ErrorCode.NOT_FOUND, "帖子不存在或未发布");
        }
        List<RelatedRecipeVO> related = new ArrayList<>();
        for (Long rid : parseIds(p.getRelatedRecipeIds())) {
            Recipe r = recipeMapper.selectById(rid);
            if (r == null || r.getDeletedAt() != null || !"published".equals(r.getStatus())) {
                continue;
            }
            related.add(new RelatedRecipeVO(r.getId(), r.getName(), r.getEmoji(),
                    r.getCoverImageUrl(), r.getCuisineCode(), r.getMinutes()));
        }
        return new MpPostVO(p.getId(), p.getColumnName(), p.getTitle(), p.getSubtitle(), p.getByline(),
                p.getEmoji(), p.getCoverImageUrl(), p.getCoverStyle(), p.getBodyMarkdown(), related);
    }

    // ---------- 工具 ----------

    private <T> T readCache(String key, TypeReference<T> type) {
        try {
            String raw = redis.opsForValue().get(key);
            if (raw == null || raw.isBlank()) {
                return null;
            }
            return objectMapper.readValue(raw, type);
        } catch (Exception e) {
            log.error("读取 Redis 缓存失败（回源 MySQL）：{} {}", key, e.getMessage());
            return null;
        }
    }

    private void writeCache(String key, Object value) {
        try {
            redis.opsForValue().set(key, objectMapper.writeValueAsString(value));
        } catch (Exception e) {
            log.error("写入 Redis 缓存失败：{} {}", key, e.getMessage());
        }
    }

    private RecipeVO toRecipeVO(Recipe r) {
        return new RecipeVO(
                r.getId(), r.getName(), r.getCuisineCode(), r.getDishType(),
                r.getMinutes(), r.getDifficulty(), r.getIntro(), r.getCoverImageUrl(), r.getEmoji(),
                parseIngredients(r.getIngredients()), parseStrings(r.getSteps()),
                r.getTips(), r.getPairing(),
                parseStrings(r.getTasteTags()), parseStrings(r.getHealthTags()), parseStrings(r.getAvoidTags()),
                r.getStatus(), r.getSortWeight(), r.getSource(),
                r.getCreatedAt(), r.getUpdatedAt());
    }

    private List<String> parseStrings(String json) {
        if (!notBlank(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<Ingredient> parseIngredients(String json) {
        if (!notBlank(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<Ingredient>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<Long> parseIds(String json) {
        if (!notBlank(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<Long>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private static OffsetDateTime toOffset(LocalDateTime t) {
        return t == null ? null : t.atOffset(ZoneOffset.UTC);
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
