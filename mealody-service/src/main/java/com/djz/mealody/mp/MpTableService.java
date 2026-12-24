package com.djz.mealody.mp;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.djz.mealody.common.BizException;
import com.djz.mealody.common.ErrorCode;
import com.djz.mealody.mp.dto.TableSaveReq;
import com.djz.mealody.mp.dto.TableVO;
import com.djz.mealody.mp.entity.MpUserTable;
import com.djz.mealody.mp.mapper.MpUserTableMapper;
import com.djz.mealody.recipe.RecipeAssembler;
import com.djz.mealody.recipe.dto.RecipeVO;
import com.djz.mealody.recipe.entity.Recipe;
import com.djz.mealody.recipe.mapper.RecipeMapper;
import lombok.RequiredArgsConstructor;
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
import java.util.List;
import java.util.Map;

/**
 * 小程序今日桌读写（09 §6.2）：
 * GET /api/mp/tables → 今天的草稿/已确认桌 + 近 30 天已确认历史（含 recipes 便于展示）；
 * PUT /api/mp/tables → 按桌保存，冲突规则同 prefs：过期/缺失 updatedAt → 409 带服务器副本；
 * DELETE /api/mp/tables/{id} → 只能删自己的、今天的桌。
 */
@Service
@RequiredArgsConstructor
public class MpTableService {

    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");
    private static final String ST_DRAFT = "draft";
    private static final String ST_CONFIRMED = "confirmed";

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
                throw new BizException(ErrorCode.CONFLICT, "这一桌已在别处更新，请使用服务器副本", toVO(row));
            }
            row.setTableDate(tableDate);
            row.setName(name);
            row.setStatus(status);
            row.setSortIndex(req.sortIndex() == null ? 0 : req.sortIndex());
            row.setRecipeIds(assembler.toJson(recipeIds));
            row.setAvoidWarning(Boolean.TRUE.equals(req.avoidWarning()));
            row.setShoppingJson(req.shopping() == null ? null : assembler.toJson(req.shopping()));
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
        row.setShoppingJson(req.shopping() == null ? null : assembler.toJson(req.shopping()));
        row.setUpdatedAt(now);
        tableMapper.insert(row);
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
                assembler.parseObject(t.getShoppingJson()),
                t.getUpdatedAt() == null ? null : t.getUpdatedAt().atOffset(ZoneOffset.UTC),
                recipes);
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
