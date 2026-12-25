package com.djz.mealody.mp;

import com.djz.mealody.common.BizException;
import com.djz.mealody.common.ErrorCode;
import com.djz.mealody.mp.dto.MeVO;
import com.djz.mealody.mp.dto.PrefsSaveReq;
import com.djz.mealody.mp.dto.PrefsVO;
import com.djz.mealody.mp.entity.MpUserPrefs;
import com.djz.mealody.mp.entity.MpUserTable;
import com.djz.mealody.mp.mapper.MpUserPrefsMapper;
import com.djz.mealody.mp.mapper.MpUserTableMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 小程序推荐设置（09 §6.2、§4.3）：
 * GET /api/mp/me → prefs + onboardingDone；
 * PUT /api/mp/me/prefs → 整份覆盖，冲突规则（禁止后写覆盖）：
 *   请求 updatedAt 早于（或缺失而服务器已有记录）→ 409，正文带服务器当前副本，不改库；
 *   等于或晚于 → 保存成功，服务器 updated_at 写为服务器当前时间。
 * 首次保存或跳过后 onboardingDone = true。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MpPrefsService {

    private static final int DISH_MIN = 2;
    private static final int DISH_MAX = 8;

    private final MpUserPrefsMapper prefsMapper;
    private final MpUserTableMapper tableMapper;
    private final ObjectMapper objectMapper;

    public MeVO me(Long userId) {
        MpUserPrefs p = prefsMapper.selectById(userId);
        if (p == null) {
            return new MeVO(false, null);
        }
        return new MeVO(Boolean.TRUE.equals(p.getOnboardingDone()), toVO(p));
    }

    /**
     * 清除该用户业务数据（09 §6.2 / DELETE /api/mp/me/data）：
     * 删 prefs 与全部桌，不删 mp_user 本身；之后再 GET me 时 onboardingDone=false（需重新引导）。
     */
    @Transactional
    public void clearData(Long userId) {
        prefsMapper.deleteById(userId);
        tableMapper.delete(new LambdaQueryWrapper<MpUserTable>().eq(MpUserTable::getUserId, userId));
        log.info("清除用户业务数据 user={}：prefs 与全部桌已删除（mp_user 保留，onboardingDone 重置为 false）", userId);
    }

    public PrefsVO savePrefs(Long userId, PrefsSaveReq req) {
        if (req == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请求体不能为空");
        }
        if (req.peopleCount() == null || req.peopleCount() < 1) {
            throw new BizException(ErrorCode.PARAM_INVALID, "人数不能小于 1");
        }
        boolean custom = Boolean.TRUE.equals(req.dishCountCustom());
        int dishCount;
        if (custom) {
            if (req.dishCount() == null || req.dishCount() < DISH_MIN || req.dishCount() > DISH_MAX) {
                throw new BizException(ErrorCode.PARAM_INVALID, "菜数须在 2~8 之间");
            }
            dishCount = req.dishCount();
        } else {
            // 未手改过菜数：菜数 = 人数+1，夹在 2~8（09 §4.3）
            dishCount = Math.min(DISH_MAX, Math.max(DISH_MIN, req.peopleCount() + 1));
        }

        MpUserPrefs existing = prefsMapper.selectById(userId);
        if (existing != null) {
            LocalDateTime serverUpdated = existing.getUpdatedAt();
            LocalDateTime reqUpdated = req.updatedAt() == null
                    ? null
                    : req.updatedAt().withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime();
            // 缺失或更早 → 409，连同服务器当前副本一起返回，客户端直接用副本替换本地
            if (reqUpdated == null || (serverUpdated != null && reqUpdated.isBefore(serverUpdated))) {
                log.warn("保存设置冲突 user={}：请求 updatedAt={} 早于(或缺失于)服务器 {}", userId, req.updatedAt(), serverUpdated);
                throw new BizException(ErrorCode.CONFLICT, "设置已在别处更新，请使用服务器副本", toVO(existing));
            }
        }

        MpUserPrefs p = existing == null ? new MpUserPrefs() : existing;
        p.setUserId(userId);
        p.setPeopleCount(req.peopleCount());
        p.setDishCount(dishCount);
        p.setDishCountCustom(custom);
        p.setTasteCodes(toJson(req.tasteCodes()));
        p.setAvoidCodes(toJson(req.avoidCodes()));
        p.setCuisineCodes(toJson(req.cuisineCodes()));
        p.setOnboardingDone(true);
        // 服务器时间戳，不用客户端时钟覆盖；截断到秒，与 MySQL DATETIME(0) 精度一致，
        // 否则库里的值会被四舍五入，客户端拿回的 updatedAt 可能早于库值导致下次写入误报 409
        p.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS));
        if (existing == null) {
            prefsMapper.insert(p);
        } else {
            prefsMapper.updateById(p);
        }
        log.info("保存推荐设置成功 user={}：人数={} 菜数={}(手改={}) 菜系={} 口味={} 忌口={}，onboardingDone=true",
                userId, p.getPeopleCount(), p.getDishCount(), Boolean.TRUE.equals(p.getDishCountCustom()),
                req.cuisineCodes(), req.tasteCodes(), req.avoidCodes());
        return toVO(p);
    }

    // ---------- 工具 ----------

    private PrefsVO toVO(MpUserPrefs p) {
        return new PrefsVO(
                p.getPeopleCount(),
                p.getDishCount(),
                Boolean.TRUE.equals(p.getDishCountCustom()),
                parseStrings(p.getTasteCodes()),
                parseStrings(p.getAvoidCodes()),
                parseStrings(p.getCuisineCodes()),
                p.getUpdatedAt() == null ? null : p.getUpdatedAt().atOffset(ZoneOffset.UTC));
    }

    private String toJson(List<String> list) {
        try {
            return objectMapper.writeValueAsString(list == null ? List.of() : list);
        } catch (Exception e) {
            throw new BizException(ErrorCode.SERVER_ERROR, "数据序列化失败");
        }
    }

    private List<String> parseStrings(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
