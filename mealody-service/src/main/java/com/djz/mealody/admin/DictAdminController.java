package com.djz.mealody.admin;

import com.djz.mealody.common.PageResult;
import com.djz.mealody.common.Result;
import com.djz.mealody.dict.DictService;
import com.djz.mealody.dict.dto.DictCreateReq;
import com.djz.mealody.dict.dto.DictUpdateReq;
import com.djz.mealody.dict.entity.DictItem;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 后台字典管理接口（09 §七：GET/POST /api/admin/dicts、PUT /api/admin/dicts/{id}） */
@RestController
@RequestMapping("/api/admin/dicts")
@RequiredArgsConstructor
public class DictAdminController {

    private final DictService dictService;

    /** 按 type 筛选 + 分页；type 不传 = 全部 */
    @GetMapping
    public Result<PageResult<DictItem>> list(@RequestParam(required = false) String type,
                                             @RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return Result.ok(dictService.list(type, page, size));
    }

    @PostMapping
    public Result<DictItem> create(@RequestBody DictCreateReq req) {
        return Result.ok(dictService.create(req));
    }

    /** 改名 / 排序 / 启停 */
    @PutMapping("/{id}")
    public Result<DictItem> update(@PathVariable Long id, @RequestBody DictUpdateReq req) {
        return Result.ok(dictService.update(id, req));
    }
}
