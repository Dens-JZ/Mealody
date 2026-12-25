package com.djz.mealody.mp;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.djz.mealody.common.BizException;
import com.djz.mealody.common.ErrorCode;
import com.djz.mealody.mp.dto.RecommendVO;
import com.djz.mealody.mp.dto.SwapReq;
import com.djz.mealody.mp.entity.MpUserPrefs;
import com.djz.mealody.mp.entity.MpUserTable;
import com.djz.mealody.mp.mapper.MpUserPrefsMapper;
import com.djz.mealody.mp.mapper.MpUserTableMapper;
import com.djz.mealody.recipe.RecipeAssembler;
import com.djz.mealody.recipe.dto.RecipeVO;
import com.djz.mealody.recipe.entity.Recipe;
import com.djz.mealody.recipe.mapper.RecipeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 服务端推荐与换菜（14-推荐算法 冻结版）。
 *
 * 生成一桌：
 *  1. 读用户 prefs；取全部上架且未软删的菜（字典停用的菜系/类型同样不进池，与 AC-04 一致）
 *  2. 个性化过滤：菜系硬过滤；忌口硬过滤（候选被忌口清空时放宽忌口重滤、菜系不放宽、avoidWarning=true）；口味只软加权
 *  3. 剔除近 15 天已确认桌出现过的菜；再去掉今天已确认桌和当天草稿已占用的菜
 *  4. 生 recommendId，候选菜 id 写 Redis SET（TTL 2 小时，同时记 userId 归属）
 *  5. 按菜数 N 的结构名额随机成桌（2 → 荤+素；≥3 → 荤、素×(N-2)、汤；缺类型先从剩余候选随机补，仍不够就少给）
 *
 * 换菜：只从该 recommendId 的 SET 里排除当前菜与当前桌已有菜后随机取 1 道，不重跑 15 天过滤。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MpRecommendService {

    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");
    private static final Duration RECO_TTL = Duration.ofHours(2);
    private static final String RECO_KEY_PREFIX = "mealody:mp:reco:";
    private static final String OWNER_KEY_SUFFIX = ":user";

    /** 14 §二 类型映射：荤菜/下饭 → 荤；素菜/快手 → 素；汤 → 汤 */
    private static final Set<String> MEAT_TYPES = Set.of("huncai", "xiafan");
    private static final Set<String> VEG_TYPES = Set.of("sucai", "kuaishou");
    private static final Set<String> SOUP_TYPES = Set.of("tang");

    private final MpUserPrefsMapper prefsMapper;
    private final MpUserTableMapper tableMapper;
    private final RecipeMapper recipeMapper;
    private final RecipeAssembler assembler;
    private final StringRedisTemplate redis;

    // ---------- 生成一桌 ----------

    public RecommendVO recommend(Long userId) {
        MpUserPrefs prefs = prefsMapper.selectById(userId);
        int dishCount = 4;
        List<String> cuisineCodes = List.of();
        List<String> avoidCodes = List.of();
        List<String> tasteCodes = List.of();
        if (prefs != null) {
            dishCount = clamp(prefs.getDishCount() == null ? 4 : prefs.getDishCount(), 2, 8);
            cuisineCodes = assembler.parseStrings(prefs.getCuisineCodes());
            avoidCodes = assembler.parseStrings(prefs.getAvoidCodes());
            tasteCodes = assembler.parseStrings(prefs.getTasteCodes());
        }
        log.info("生成推荐 user={}：菜数={}，菜系限制={}，忌口={}，口味偏好={}",
                userId, dishCount, cuisineCodes, avoidCodes, tasteCodes);

        // 步骤 2：全部上架且未软删的菜（+ 字典停用过滤，与 AC-04 一致）
        List<Recipe> all = recipeMapper.selectList(new LambdaQueryWrapper<Recipe>()
                .isNull(Recipe::getDeletedAt)
                .eq(Recipe::getStatus, "published")
                .inSql(Recipe::getCuisineCode, "SELECT code FROM dict_item WHERE type = 'cuisine' AND enabled = 1")
                .inSql(Recipe::getDishType, "SELECT code FROM dict_item WHERE type = 'dish_category' AND enabled = 1"));

        // 步骤 3：个性化设置过滤 —— 菜系硬过滤
        List<Recipe> byCuisine = new ArrayList<>();
        for (Recipe r : all) {
            if (cuisineCodes.isEmpty() || cuisineCodes.contains(r.getCuisineCode())) {
                byCuisine.add(r);
            }
        }

        // 步骤 3：忌口硬过滤
        List<Recipe> byAvoid = new ArrayList<>();
        for (Recipe r : byCuisine) {
            if (!hitsAvoid(r, avoidCodes)) {
                byAvoid.add(r);
            }
        }

        // 若忌口把候选清空（且是忌口造成的）→ 放宽忌口再滤一次，菜系硬过滤绝不放宽，并返回 avoidWarning=true
        boolean avoidWarning = false;
        List<Recipe> personal;
        if (byAvoid.isEmpty() && !byCuisine.isEmpty() && !avoidCodes.isEmpty()) {
            avoidWarning = true;
            personal = byCuisine;
        } else {
            personal = byAvoid;
        }

        LocalDate today = LocalDate.now(SHANGHAI);

        // 步骤 4：剔除近 15 天已确认桌出现过的菜谱 id
        Set<Long> recentIds = new HashSet<>();
        List<MpUserTable> recentTables = tableMapper.selectList(new LambdaQueryWrapper<MpUserTable>()
                .eq(MpUserTable::getUserId, userId)
                .eq(MpUserTable::getStatus, "confirmed")
                .ge(MpUserTable::getTableDate, today.minusDays(14)));
        for (MpUserTable t : recentTables) {
            recentIds.addAll(assembler.parseIds(t.getRecipeIds()));
        }

        // 步骤 5：再去掉当天其它已确认桌和当前草稿已占用的 id
        Set<Long> todayIds = new HashSet<>();
        List<MpUserTable> todayTables = tableMapper.selectList(new LambdaQueryWrapper<MpUserTable>()
                .eq(MpUserTable::getUserId, userId)
                .eq(MpUserTable::getTableDate, today));
        for (MpUserTable t : todayTables) {
            todayIds.addAll(assembler.parseIds(t.getRecipeIds()));
        }

        List<Recipe> candidates = new ArrayList<>();
        for (Recipe r : personal) {
            if (!recentIds.contains(r.getId()) && !todayIds.contains(r.getId())) {
                candidates.add(r);
            }
        }
        log.info("推荐候选过滤 user={}：上架总池={} → 菜系后={} → 忌口后={}（avoidWarning={}）→ 剔除近15天{}个+今日占用{}个 → 候选={}",
                userId, all.size(), byCuisine.size(), byAvoid.size(), avoidWarning,
                recentIds.size(), todayIds.size(), candidates.size());

        // 步骤 6：生成 recommendId，候选写 Redis SET（TTL 2 小时）+ 归属记录
        String recommendId = UUID.randomUUID().toString().replace("-", "");
        String setKey = recoKey(recommendId);
        if (!candidates.isEmpty()) {
            String[] ids = new String[candidates.size()];
            for (int i = 0; i < candidates.size(); i++) {
                ids[i] = String.valueOf(candidates.get(i).getId());
            }
            redis.opsForSet().add(setKey, ids);
            redis.expire(setKey, RECO_TTL);
        }
        redis.opsForValue().set(ownerKey(recommendId), String.valueOf(userId), RECO_TTL);

        // 步骤 7：按结构名额组成一桌
        List<Recipe> picked = compose(candidates, dishCount, tasteCodes);
        List<RecipeVO> voList = assembler.toVOList(picked);
        List<String> names = new ArrayList<>();
        for (Recipe p : picked) {
            names.add(p.getName());
        }
        log.info("推荐完成 user={}：recommendId={}，成桌 {} 道 {}，avoidWarning={}",
                userId, recommendId, picked.size(), names, avoidWarning);
        return new RecommendVO(recommendId, voList, avoidWarning);
    }

    // ---------- 换一道 ----------

    /**
     * 从该次 recommendId 的 SET 中排除当前菜与当前桌已有菜后随机取 1 道。
     * 成功返回新菜；没有候选返回 null（「暂时没有其他合适的选择」）；
     * recommendId 不存在/过期/不属于当前用户 → 抛 404 让小程序重新生成。
     */
    public RecipeVO swap(Long userId, SwapReq req) {
        if (req == null || req.recommendId() == null || req.recommendId().isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "缺少 recommendId");
        }
        String rid = req.recommendId().trim();

        // 归属校验：别人的、过期的、不存在的都不给换（ALG5）
        String owner = redis.opsForValue().get(ownerKey(rid));
        if (owner == null || !owner.equals(String.valueOf(userId))) {
            log.warn("换菜失败 user={}：recommendId={} 不存在/已过期/不属于该用户", userId, rid);
            throw new BizException(ErrorCode.NOT_FOUND, "推荐已过期或不存在，请重新生成");
        }

        Set<Long> exclude = new HashSet<>();
        if (req.recipeId() != null) {
            exclude.add(req.recipeId());
        }
        if (req.recipeIds() != null) {
            for (Long id : req.recipeIds()) {
                if (id != null) {
                    exclude.add(id);
                }
            }
        }

        Set<String> members = redis.opsForSet().members(recoKey(rid));
        List<Long> pool = new ArrayList<>();
        if (members != null) {
            for (String m : members) {
                try {
                    long id = Long.parseLong(m);
                    if (!exclude.contains(id)) {
                        pool.add(id);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        if (pool.isEmpty()) {
            log.info("换菜无候选 user={} recommendId={}：SET 内可选菜已用完", userId, rid);
            return null;
        }

        // 打乱顺序逐个试：跳过已下架/软删/字典停用的（SET 是生成时快照，中间后台可能改过）
        Collections.shuffle(pool);
        for (Long id : pool) {
            Recipe r = recipeMapper.selectById(id);
            if (r != null && r.getDeletedAt() == null && "published".equals(r.getStatus())) {
                log.info("换菜成功 user={} recommendId={}：换掉={} → 换成={}({})", userId, rid, req.recipeId(), r.getName(), r.getId());
                return assembler.toVO(r);
            }
        }
        log.info("换菜无候选 user={} recommendId={}：候选已全部下架/删除", userId, rid);
        return null;
    }

    // ---------- 内部 ----------

    /** 按结构名额随机成桌：2 → 荤+素；≥3 → 荤、素×(N-2)、汤 */
    private List<Recipe> compose(List<Recipe> candidates, int n, List<String> tasteCodes) {
        List<Recipe> picked = new ArrayList<>();
        if (candidates.isEmpty()) {
            return picked;
        }
        List<String> slots = new ArrayList<>();
        if (n == 2) {
            slots.add("meat");
            slots.add("veg");
        } else {
            slots.add("meat");
            for (int i = 0; i < n - 2; i++) {
                slots.add("veg");
            }
            slots.add("soup");
        }

        Set<Long> used = new HashSet<>();
        for (String slot : slots) {
            List<Recipe> fit = new ArrayList<>();
            for (Recipe r : candidates) {
                if (!used.contains(r.getId()) && slot.equals(slotOf(r))) {
                    fit.add(r);
                }
            }
            if (fit.isEmpty()) {
                continue;
            }
            Recipe pick = pickWithTastePreference(fit, tasteCodes);
            picked.add(pick);
            used.add(pick.getId());
        }

        // 某类型不够：先从剩余候选里随机补；仍不够就少给（绝不跨到未勾选菜系 —— candidates 已是过滤后的）
        if (picked.size() < n) {
            List<Recipe> rest = new ArrayList<>();
            for (Recipe r : candidates) {
                if (!used.contains(r.getId())) {
                    rest.add(r);
                }
            }
            Collections.shuffle(rest);
            for (Recipe r : rest) {
                if (picked.size() >= n) {
                    break;
                }
                picked.add(r);
                used.add(r.getId());
            }
        }
        return picked;
    }

    /** 口味软约束：优先从命中口味偏好的里随机；没有命中就全体随机 */
    private Recipe pickWithTastePreference(List<Recipe> pool, List<String> tasteCodes) {
        List<Recipe> use = pool;
        if (tasteCodes != null && !tasteCodes.isEmpty()) {
            List<Recipe> match = new ArrayList<>();
            for (Recipe r : pool) {
                if (matchesTaste(r, tasteCodes)) {
                    match.add(r);
                }
            }
            if (!match.isEmpty()) {
                use = match;
            }
        }
        return use.get(ThreadLocalRandom.current().nextInt(use.size()));
    }

    private boolean matchesTaste(Recipe r, List<String> tasteCodes) {
        List<String> tags = assembler.parseStrings(r.getTasteTags());
        for (String t : tags) {
            if (tasteCodes.contains(t)) {
                return true;
            }
        }
        return false;
    }

    private boolean hitsAvoid(Recipe r, List<String> avoidCodes) {
        if (avoidCodes == null || avoidCodes.isEmpty()) {
            return false;
        }
        List<String> tags = assembler.parseStrings(r.getAvoidTags());
        for (String t : tags) {
            if (avoidCodes.contains(t)) {
                return true;
            }
        }
        return false;
    }

    private String slotOf(Recipe r) {
        String t = r.getDishType();
        if (t != null) {
            if (MEAT_TYPES.contains(t)) {
                return "meat";
            }
            if (VEG_TYPES.contains(t)) {
                return "veg";
            }
            if (SOUP_TYPES.contains(t)) {
                return "soup";
            }
        }
        return "other";
    }

    private static String recoKey(String recommendId) {
        return RECO_KEY_PREFIX + recommendId;
    }

    private static String ownerKey(String recommendId) {
        return RECO_KEY_PREFIX + recommendId + OWNER_KEY_SUFFIX;
    }

    private static int clamp(int v, int min, int max) {
        return Math.min(max, Math.max(min, v));
    }
}
