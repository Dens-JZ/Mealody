package com.djz.mealody.admin;

import com.djz.mealody.common.PageResult;
import com.djz.mealody.common.Result;
import com.djz.mealody.notice.NoticeService;
import com.djz.mealody.notice.dto.NoticeSaveReq;
import com.djz.mealody.notice.dto.NoticeVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 后台公告接口（09 §七：GET/POST /api/admin/notices、GET/PUT /api/admin/notices/{id}） */
@RestController
@RequestMapping("/api/admin/notices")
@RequiredArgsConstructor
public class NoticeAdminController {

    private final NoticeService noticeService;

    @GetMapping
    public Result<PageResult<NoticeVO>> list(@RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return Result.ok(noticeService.list(page, size));
    }

    @PostMapping
    public Result<NoticeVO> create(@RequestBody NoticeSaveReq req) {
        return Result.ok(noticeService.create(req));
    }

    @GetMapping("/{id}")
    public Result<NoticeVO> get(@PathVariable Long id) {
        return Result.ok(noticeService.get(id));
    }

    @PutMapping("/{id}")
    public Result<NoticeVO> update(@PathVariable Long id, @RequestBody NoticeSaveReq req) {
        return Result.ok(noticeService.update(id, req));
    }
}
