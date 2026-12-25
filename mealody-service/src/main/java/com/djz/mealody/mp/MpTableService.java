package com.djz.mealody.mp;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.djz.mealody.common.BizException;
import com.djz.mealody.common.ErrorCode;
import com.djz.mealody.mp.dto.TableSaveReq;
import com.djz.mealody.mp.dto.TableVO;
import com.djz.mealody.mp.entity.MpUserTable;
import com.djz.mealody.mp.mapper.MpUserTableMapper;
import com.djz.mealody.recipe.RecipeAssembler;
import com.djz.mealody.recipe.dto.Ingredient;
import com.djz.mealody.recipe.dto.RecipeVO;
import com.djz.mealody.recipe.entity.Recipe;
import com.djz.mealody.recipe.mapper.RecipeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 小程序今日桌读写（09 §6.2）：
 * GET /api/mp/tables → 今天的草稿/已确认桌 + 近 30 天已确认历史（含 recipes 便于展示）；
 * PUT /api/mp/tables → 按桌保存，冲突规则同 prefs：过期/缺失 updatedAt → 409 带服务器副本；
 * DELETE /api/mp/tables/{id} → 只能删自己的、今天的桌。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MpTableService {

    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");
    private static final String ST_DRAFT = "draft";
    private static final String ST_CONFIRMED = "confirmed";
    /** 清单自动项分组顺序（12 §五）；手动加项固定进「其他」 */
    private static final List<String> ING_GROUP_ORDER = List.of("肉蛋水产", "蔬菜豆品", "调料辅料");
    private static final String OTHER_GROUP = "其他";
    /** 用量形如「数字 + 单位」（如 250g、2勺），用于同单位求和合并 */
    private static final Pattern AMOUNT_PATTERN = Pattern.compile("^(\\d+(?:\\.\\d+)?)\\s*(.*)$");

    private final MpUserTableMapper tableMapper;
    private final RecipeMapper recipeMapper;
    private final RecipeAssembler assembler;

    // ---------- 列表 ----------

    public List<TableVO> list(Long userId, String from, String to) {
        LocalDate today = LocalDate.now(SHANGHAI);
        String fromStr = from == null ? "" : from.trim();
        String toStr = to == null ? "" : to.trim();

        List<MpUserTable> rows;
        if (!fromStr.isEmpty() || !toStr.isEmpty()) {
            // 传了 from/to：按日期范围取已确认桌（yyyy-MM-dd）
            LocalDate f = parseDate(fromStr, today.minusDays(29));
            LocalDate t = parseDate(toStr, today);
            rows = tableMapper.selectList(new LambdaQueryWrapper<MpUserTable>()
                    .eq(MpUserTable::getUserId, userId)
                    .eq(MpUserTable::getStatus, ST_CONFIRMED)
                    .ge(MpUserTable::getTableDate, f)
                    .le(MpUserTable::getTableDate, t));
            rows.sort(Comparator.comparing(MpUserTable::getTableDate).reversed()
                    .thenComparing(MpUserTable::getSortIndex, Comparator.nullsLast(Integer::compareTo))
                    .thenComparing(MpUserTable::getId));
            return toVOList(rows);
        }

        // 默认：今天的草稿/已确认桌 + 近 30 天已确认历史（不含今天）
        List<MpUserTable> all = tableMapper.selectList(new LambdaQueryWrapper<MpUserTable>()
                .eq(MpUserTable::getUserId, userId)
                .ge(MpUserTable::getTableDate, today.minusDays(29)));
        List<MpUserTable> todayConfirmed = new ArrayList<>();
        List<MpUserTable> todayDraft = new ArrayList<>();
        List<MpUserTable> history = new ArrayList<>();
        for (MpUserTable t : all) {
            if (today.equals(t.getTableDate())) {
                if (ST_CONFIRMED.equals(t.getStatus())) {
                    todayConfirmed.add(t);
                } else if (ST_DRAFT.equals(t.getStatus())) {
                    todayDraft.add(t);
                }
            } else if (ST_CONFIRMED.equals(t.getStatus())) {
                history.add(t);
            }
        }
        todayConfirmed.sort(Comparator.comparing(MpUserTable::getSortIndex, Comparator.nullsLast(Integer::compareTo))
                .thenComparing(MpUserTable::getId));
        todayDraft.sort(Comparator.comparing(MpUserTable::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())));
        history.sort(Comparator.comparing(MpUserTable::getTableDate).reversed()
                .thenComparing(MpUserTable::getSortIndex, Comparator.nullsLast(Integer::compareTo))
                .thenComparing(MpUserTable::getId));

        List<MpUserTable> ordered = new ArrayList<>();
        ordered.addAll(todayConfirmed);
        ordered.addAll(todayDraft);
        ordered.addAll(history);
        return toVOList(ordered);
    }

    // ---------- 保存 ----------

    public TableVO save(Long userId, TableSaveReq req) {
        if (req == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请求体不能为空");
        }
        String status = req.status() == null ? "" : req.status().trim();
        if (!ST_DRAFT.equals(status) && !ST_CONFIRMED.equals(status)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "status 只能是 draft 或 confirmed");
        }
        LocalDate tableDate = parseDate(req.tableDate(), LocalDate.now(SHANGHAI));

        // 桌名：确认后必填，≤10 字；草稿可空（但给了也校验长度）
        String name = req.name() == null ? null : req.name().trim();
        if (ST_CONFIRMED.equals(status)) {
            if (name == null || name.isEmpty()) {
                throw new BizException(ErrorCode.PARAM_INVALID, "先给这桌起个名字吧");
            }
            if (name.length() > 10) {
                throw new BizException(ErrorCode.PARAM_INVALID, "桌名不超过 10 个字");
            }
        } else if (name != null && name.length() > 10) {
            throw new BizException(ErrorCode.PARAM_INVALID, "桌名不超过 10 个字");
        }

        List<Long> recipeIds = req.recipeIds() == null ? List.of() : req.recipeIds();
        if (ST_CONFIRMED.equals(status) && recipeIds.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "这一桌还没有菜，不能确认");
        }

        // 截断到秒：与 MySQL DATETIME(0) 精度一致，避免 updatedAt 回读四舍五入导致下次写入误报 409
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS);

        if (req.id() != null) {
            MpUserTable row = tableMapper.selectById(req.id());
            if (row == null) {
                throw new BizException(ErrorCode.NOT_FOUND, "桌不存在");
            }
            if (!row.getUserId().equals(userId)) {
                // 别人的桌：按不存在处理，不暴露
                throw new BizException(ErrorCode.NOT_FOUND, "桌不存在");
            }
            // 冲突规则（09 §6.2）：请求 updatedAt 早于服务器当前值（或缺失）→ 409 带服务器副本
            LocalDateTime reqUpdated = toUtc(req.updatedAt());
            if (reqUpdated == null || (row.getUpdatedAt() != null && reqUpdated.isBefore(row.getUpdatedAt()))) {
                log.warn("保存桌冲突 user={} id={}：请求 updatedAt={} 早于(或缺失于)服务器 {}",
                        userId, req.id(), req.updatedAt(), row.getUpdatedAt());
                throw new BizException(ErrorCode.CONFLICT, "这一桌已在别处更新，请使用服务器副本", toVO(row));
            }
            row.setTableDate(tableDate);
            row.setName(name);
            row.setStatus(status);
            row.setSortIndex(req.sortIndex() == null ? 0 : req.sortIndex());
            List<Long> oldIds = assembler.parseIds(row.getRecipeIds());
            Object reqShopping = req.shopping() == null ? null : normalizeShopping(req.shopping());
            log.info("保存桌 user={} id={} status={} name={} recipeIds {} → {}（菜谱变化={}）",
                    userId, row.getId(), status, name, oldIds, recipeIds, !oldIds.equals(recipeIds));
            row.setRecipeIds(assembler.toJson(recipeIds));
            row.setAvoidWarning(Boolean.TRUE.equals(req.avoidWarning()));
            // 清单规则（11 第7课）：
            //   换菜/重排/加菜（菜谱列表变了）→ 自动项按新菜谱重建、已勾自动项清空，手动项保留
            //   菜谱没变 → 以客户端提交的 shopping（勾选/手动加项）为准；没提交就保留原值
            if (!oldIds.equals(recipeIds)) {
                Object manualSource = reqShopping != null ? reqShopping : assembler.parseObject(row.getShoppingJson());
                row.setShoppingJson(assembler.toJson(mergeShopping(manualSource, loadRecipes(recipeIds))));
            } else if (reqShopping != null) {
                row.setShoppingJson(assembler.toJson(reqShopping));
            }
            row.setUpdatedAt(now);
            tableMapper.updateById(row);
            return toVO(row);
        }

        // 新建草稿 / 新桌（客户端没有 updatedAt，直接建）
        MpUserTable row = new MpUserTable();
        row.setUserId(userId);
        row.setTableDate(tableDate);
        row.setName(name);
        row.setStatus(status);
        row.setSortIndex(req.sortIndex() == null ? 0 : req.sortIndex());
        row.setRecipeIds(assembler.toJson(recipeIds));
        row.setAvoidWarning(Boolean.TRUE.equals(req.avoidWarning()));
        Object reqShopping = req.shopping() == null ? null : normalizeShopping(req.shopping());
        if (reqShopping != null) {
            row.setShoppingJson(assembler.toJson(reqShopping));
        } else if (!recipeIds.isEmpty()) {
            row.setShoppingJson(assembler.toJson(mergeShopping(null, loadRecipes(recipeIds))));
        }
        row.setUpdatedAt(now);
        tableMapper.insert(row);
        log.info("新建桌 user={} id={} status={} name={} recipeIds={}", userId, row.getId(), status, name, recipeIds);
        return toVO(row);
    }

    // ---------- 删除 ----------

    /** 删除今天的某一桌：只能删当前用户自己的桌（09 §6.2） */
    public void delete(Long userId, Long id) {
        MpUserTable row = tableMapper.selectById(id);
        if (row == null || !row.getUserId().equals(userId)) {
            throw new BizException(ErrorCode.NOT_FOUND, "桌不存在");
        }
        LocalDate today = LocalDate.now(SHANGHAI);
        if (!today.equals(row.getTableDate())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "只能取消今天的桌");
        }
        tableMapper.deleteById(id);
        log.info("删除桌 user={} id={}（name={} status={}）", userId, id, row.getName(), row.getStatus());
    }

    // ---------- 内部 ----------

    private List<TableVO> toVOList(List<MpUserTable> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        // 批量取本页涉及的所有菜谱，避免 N+1
        List<Long> allIds = new ArrayList<>();
        for (MpUserTable t : rows) {
            for (Long id : assembler.parseIds(t.getRecipeIds())) {
                if (!allIds.contains(id)) {
                    allIds.add(id);
                }
            }
        }
        Map<Long, Recipe> recipeMap = new HashMap<>();
        if (!allIds.isEmpty()) {
            List<Recipe> recipes = recipeMapper.selectBatchIds(allIds);
            for (Recipe r : recipes) {
                recipeMap.put(r.getId(), r);
            }
        }
        List<TableVO> out = new ArrayList<>();
        for (MpUserTable t : rows) {
            out.add(toVO(t, recipeMap));
        }
        return out;
    }

    private TableVO toVO(MpUserTable t) {
        Map<Long, Recipe> recipeMap = new HashMap<>();
        List<Long> ids = assembler.parseIds(t.getRecipeIds());
        if (!ids.isEmpty()) {
            for (Recipe r : recipeMapper.selectBatchIds(ids)) {
                recipeMap.put(r.getId(), r);
            }
        }
        return toVO(t, recipeMap);
    }

    private TableVO toVO(MpUserTable t, Map<Long, Recipe> recipeMap) {
        List<Long> ids = assembler.parseIds(t.getRecipeIds());
        List<RecipeVO> recipes = new ArrayList<>();
        for (Long id : ids) {
            Recipe r = recipeMap.get(id);
            if (r != null) {
                recipes.add(assembler.toVO(r));
            }
        }
        return new TableVO(
                t.getId(),
                t.getTableDate() == null ? null : t.getTableDate().toString(),
                t.getName(),
                t.getStatus(),
                t.getSortIndex(),
                ids,
                Boolean.TRUE.equals(t.getAvoidWarning()),
                resolveShopping(t, ids, recipeMap),
                t.getUpdatedAt() == null ? null : t.getUpdatedAt().atOffset(ZoneOffset.UTC),
                recipes);
    }

    /** 清单：优先用已存快照；还没存过（shopping_json 为空）时按菜谱食材现场生成一份（不落库） */
    private Object resolveShopping(MpUserTable t, List<Long> ids, Map<Long, Recipe> recipeMap) {
        Object stored = assembler.parseObject(t.getShoppingJson());
        if (stored != null) {
            return stored;
        }
        List<Recipe> recs = new ArrayList<>();
        for (Long id : ids) {
            Recipe r = recipeMap.get(id);
            if (r != null) {
                recs.add(r);
            }
        }
        if (recs.isEmpty()) {
            return null;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("groups", buildAutoGroups(recs));
        return out;
    }

    private List<Recipe> loadRecipes(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<Recipe> found = recipeMapper.selectBatchIds(ids);
        Map<Long, Recipe> map = new HashMap<>();
        for (Recipe r : found) {
            map.put(r.getId(), r);
        }
        List<Recipe> ordered = new ArrayList<>();
        for (Long id : ids) {
            Recipe r = map.get(id);
            if (r != null) {
                ordered.add(r);
            }
        }
        return ordered;
    }

    /** 校验并规范化客户端提交的 shopping 结构（12 §五） */
    @SuppressWarnings("unchecked")
    private Object normalizeShopping(Object raw) {
        if (raw == null) {
            return null;
        }
        if (!(raw instanceof Map)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "shopping 格式不正确");
        }
        Object groupsRaw = ((Map<String, Object>) raw).get("groups");
        if (groupsRaw == null) {
            groupsRaw = List.of();
        }
        if (!(groupsRaw instanceof List)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "shopping.groups 必须是数组");
        }
        List<Map<String, Object>> groups = new ArrayList<>();
        for (Object gRaw : (List<Object>) groupsRaw) {
            if (!(gRaw instanceof Map)) {
                continue;
            }
            Map<String, Object> g = (Map<String, Object>) gRaw;
            Object nameRaw = g.get("name");
            String gname = nameRaw == null ? "" : nameRaw.toString().trim();
            if (gname.isEmpty()) {
                gname = OTHER_GROUP;
            }
            Object itemsRaw = g.get("items");
            List<Map<String, Object>> items = new ArrayList<>();
            if (itemsRaw instanceof List) {
                for (Object iRaw : (List<Object>) itemsRaw) {
                    if (!(iRaw instanceof Map)) {
                        continue;
                    }
                    Map<String, Object> it = (Map<String, Object>) iRaw;
                    Object inameRaw = it.get("name");
                    String iname = inameRaw == null ? "" : inameRaw.toString().trim();
                    if (iname.isEmpty()) {
                        continue;
                    }
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("name", iname);
                    item.put("amount", it.get("amount") == null ? "" : it.get("amount").toString().trim());
                    item.put("checked", Boolean.TRUE.equals(it.get("checked")));
                    item.put("manual", Boolean.TRUE.equals(it.get("manual")));
                    items.add(item);
                }
            }
            if (!items.isEmpty()) {
                Map<String, Object> outGroup = new LinkedHashMap<>();
                outGroup.put("name", gname);
                outGroup.put("items", items);
                groups.add(outGroup);
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("groups", groups);
        return out;
    }

    /** 按这一桌的菜谱重建自动项：三组固定顺序；同名食材合并用量；全部未勾选 */
    private List<Map<String, Object>> buildAutoGroups(List<Recipe> recipes) {
        Map<String, Map<String, List<String>>> byGroup = new LinkedHashMap<>();
        for (String gname : ING_GROUP_ORDER) {
            byGroup.put(gname, new LinkedHashMap<>());
        }
        byGroup.put(OTHER_GROUP, new LinkedHashMap<>());
        for (Recipe r : recipes) {
            for (Ingredient ing : assembler.parseIngredients(r.getIngredients())) {
                if (ing == null || ing.name() == null || ing.name().isBlank()) {
                    continue;
                }
                String g = ing.group() == null ? "" : ing.group();
                if (!byGroup.containsKey(g)) {
                    g = OTHER_GROUP;
                }
                List<String> amounts = byGroup.get(g).computeIfAbsent(ing.name().trim(), k -> new ArrayList<>());
                amounts.add(ing.amount() == null ? "" : ing.amount().trim());
            }
        }
        List<Map<String, Object>> groups = new ArrayList<>();
        List<String> order = new ArrayList<>(ING_GROUP_ORDER);
        order.add(OTHER_GROUP);
        for (String gname : order) {
            Map<String, List<String>> names = byGroup.get(gname);
            if (names == null || names.isEmpty()) {
                continue;
            }
            List<Map<String, Object>> items = new ArrayList<>();
            for (Map.Entry<String, List<String>> e : names.entrySet()) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("name", e.getKey());
                item.put("amount", mergeAmounts(e.getValue()));
                item.put("checked", false);
                item.put("manual", false);
                items.add(item);
            }
            Map<String, Object> group = new LinkedHashMap<>();
            group.put("name", gname);
            group.put("items", items);
            groups.add(group);
        }
        return groups;
    }

    /**
     * 同名食材用量合并：完全相同只留一份；全是「数字+同单位」则求和；
     * 单位不同或非数值则并列（不擅自换算，也不丢用量）。
     */
    private String mergeAmounts(List<String> amounts) {
        List<String> distinct = new ArrayList<>();
        for (String a : amounts) {
            String t = a == null ? "" : a.trim();
            if (!t.isEmpty() && !distinct.contains(t)) {
                distinct.add(t);
            }
        }
        if (distinct.isEmpty()) {
            return "";
        }
        if (distinct.size() == 1) {
            return distinct.get(0);
        }
        double sum = 0d;
        String unit = null;
        boolean numericOk = true;
        for (String a : distinct) {
            Matcher m = AMOUNT_PATTERN.matcher(a);
            if (!m.matches()) {
                numericOk = false;
                break;
            }
            String u = m.group(2).trim();
            if (unit == null) {
                unit = u;
            } else if (!unit.equals(u)) {
                numericOk = false;
                break;
            }
            sum += Double.parseDouble(m.group(1));
        }
        if (numericOk) {
            String num = (sum == Math.rint(sum)) ? String.valueOf((long) sum) : String.valueOf(sum);
            return num + (unit == null ? "" : unit);
        }
        return String.join(" + ", distinct);
    }

    /** 菜谱变了时的清单：新的自动组 + 从旧清单里保留下来的手动项（归「其他」组，保留勾选状态） */
    @SuppressWarnings("unchecked")
    private Object mergeShopping(Object manualSource, List<Recipe> recipes) {
        List<Map<String, Object>> autoGroups = buildAutoGroups(recipes);
        List<Map<String, Object>> manualItems = new ArrayList<>();
        if (manualSource instanceof Map) {
            Object gr = ((Map<String, Object>) manualSource).get("groups");
            if (gr instanceof List) {
                for (Object g : (List<Object>) gr) {
                    if (!(g instanceof Map)) {
                        continue;
                    }
                    Object its = ((Map<String, Object>) g).get("items");
                    if (!(its instanceof List)) {
                        continue;
                    }
                    for (Object i : (List<Object>) its) {
                        if (!(i instanceof Map)) {
                            continue;
                        }
                        Map<String, Object> it = (Map<String, Object>) i;
                        if (Boolean.TRUE.equals(it.get("manual")) && it.get("name") != null) {
                            Map<String, Object> m = new LinkedHashMap<>();
                            m.put("name", it.get("name").toString());
                            m.put("amount", it.get("amount") == null ? "" : it.get("amount").toString());
                            m.put("checked", Boolean.TRUE.equals(it.get("checked")));
                            m.put("manual", true);
                            manualItems.add(m);
                        }
                    }
                }
            }
        }
        List<Map<String, Object>> groups = new ArrayList<>(autoGroups);
        if (!manualItems.isEmpty()) {
            Map<String, Object> other = new LinkedHashMap<>();
            other.put("name", OTHER_GROUP);
            other.put("items", manualItems);
            groups.add(other);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("groups", groups);
        return out;
    }

    private static LocalDate parseDate(String s, LocalDate defaultValue) {
        if (s == null || s.isBlank()) {
            return defaultValue;
        }
        try {
            return LocalDate.parse(s.trim());
        } catch (DateTimeParseException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "日期格式应为 yyyy-MM-dd");
        }
    }

    private static LocalDateTime toUtc(OffsetDateTime t) {
        return t == null ? null : t.withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }
}
