package com.djz.mealody.dict;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.djz.mealody.common.BizException;
import com.djz.mealody.common.ErrorCode;
import com.djz.mealody.common.PageResult;
import com.djz.mealody.content.ContentVersionService;
import com.djz.mealody.dict.dto.DictCreateReq;
import com.djz.mealody.dict.dto.DictUpdateReq;
import com.djz.mealody.dict.entity.DictItem;
import com.djz.mealody.dict.mapper.DictItemMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.regex.Pattern;

/** 字典管理（10 §4.4 / 09 §七）：四类字典 CRUD、启停、排序；写入后内容版本 +1 并清缓存 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DictService {

    private static final Set<String> TYPES = Set.of("cuisine", "dish_category", "taste", "avoid");
    /** 稳定编码：小写字母开头，仅小写字母/数字/下划线 */
    private static final Pattern CODE_PATTERN = Pattern.compile("^[a-z][a-z0-9_]{0,31}$");

    private final DictItemMapper dictItemMapper;
    private final ContentVersionService contentVersionService;

    public PageResult<DictItem> list(String type, int page, int size) {
        if (type != null && !type.isBlank() && !TYPES.contains(type)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "type 不合法");
        }
        int safePage = Math.max(page, 1);
        int safeSize = size <= 0 ? 20 : Math.min(size, 100);

        LambdaQueryWrapper<DictItem> wrapper = new LambdaQueryWrapper<DictItem>()
                .eq(type != null && !type.isBlank(), DictItem::getType, type)
                .orderByAsc(DictItem::getType, DictItem::getSort, DictItem::getId);

        Page<DictItem> result = dictItemMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        return new PageResult<>(result.getTotal(), safePage, safeSize, result.getRecords());
    }

    public DictItem create(DictCreateReq req) {
        if (req == null || req.type() == null || !TYPES.contains(req.type())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "type 不合法");
        }
        if (req.code() == null || !CODE_PATTERN.matcher(req.code()).matches()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "code 须以小写字母开头，仅含小写字母/数字/下划线，最长 32");
        }
        String name = validateName(req.name());

        Long exists = dictItemMapper.selectCount(new LambdaQueryWrapper<DictItem>()
                .eq(DictItem::getType, req.type())
                .eq(DictItem::getCode, req.code()));
        if (exists != null && exists > 0) {
            throw new BizException(ErrorCode.CONFLICT, "同类型下编码已存在");
        }

        DictItem item = new DictItem();
        item.setType(req.type());
        item.setCode(req.code());
        item.setName(name);
        item.setSort(req.sort() == null ? 0 : req.sort());
        item.setEnabled(req.enabled() == null ? Boolean.TRUE : req.enabled());
        try {
            dictItemMapper.insert(item);
        } catch (DuplicateKeyException e) {
            // 并发下唯一键兜底
            throw new BizException(ErrorCode.CONFLICT, "同类型下编码已存在");
        }
        contentVersionService.bumpAndEvict();
        log.info("字典新增：type={} code={} name={} sort={} enabled={}", item.getType(), item.getCode(), item.getName(), item.getSort(), item.getEnabled());
        return item;
    }

    /** 只允许改 name / sort / enabled；code 与 type 新建后不可改（10 §4.4） */
    public DictItem update(Long id, DictUpdateReq req) {
        DictItem item = dictItemMapper.selectById(id);
        if (item == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "字典项不存在");
        }
        if (req == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请求体不能为空");
        }
        if (req.name() != null) {
            item.setName(validateName(req.name()));
        }
        if (req.sort() != null) {
            item.setSort(req.sort());
        }
        if (req.enabled() != null) {
            item.setEnabled(req.enabled());
        }
        dictItemMapper.updateById(item);
        contentVersionService.bumpAndEvict();
        log.info("字典修改：id={} type={} code={} name={} sort={} enabled={}",
                item.getId(), item.getType(), item.getCode(), item.getName(), item.getSort(), item.getEnabled());
        return item;
    }

    private String validateName(String name) {
        if (name == null || name.isBlank() || name.trim().length() > 64) {
            throw new BizException(ErrorCode.PARAM_INVALID, "名称不能为空且不超过 64 字");
        }
        return name.trim();
    }
}
