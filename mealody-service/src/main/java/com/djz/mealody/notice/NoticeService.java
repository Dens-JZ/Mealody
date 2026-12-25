package com.djz.mealody.notice;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.djz.mealody.common.BizException;
import com.djz.mealody.common.ErrorCode;
import com.djz.mealody.common.PageResult;
import com.djz.mealody.content.ContentVersionService;
import com.djz.mealody.notice.dto.NoticeSaveReq;
import com.djz.mealody.notice.dto.NoticeVO;
import com.djz.mealody.notice.entity.Notice;
import com.djz.mealody.notice.mapper.NoticeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

/** 后台公告管理（10 §4.6、09 §七）：置顶、启停、生效期、展示日期；写入后递增内容版本 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NoticeService {

    private final NoticeMapper noticeMapper;
    private final ContentVersionService contentVersionService;

    public PageResult<NoticeVO> list(int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = size <= 0 ? 20 : Math.min(size, 100);
        LambdaQueryWrapper<Notice> wrapper = new LambdaQueryWrapper<Notice>()
                .orderByDesc(Notice::getPinned)
                .orderByDesc(Notice::getPublishedAt)
                .orderByDesc(Notice::getId);
        Page<Notice> p = noticeMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        List<NoticeVO> rows = p.getRecords().stream().map(this::toVO).toList();
        return new PageResult<>(p.getTotal(), safePage, safeSize, rows);
    }

    public NoticeVO get(Long id) {
        return toVO(require(id));
    }

    public NoticeVO create(NoticeSaveReq req) {
        validate(req);
        Notice n = new Notice();
        applyReq(n, req);
        if (n.getPinned() == null) n.setPinned(false);
        if (n.getEnabled() == null) n.setEnabled(true);
        noticeMapper.insert(n);
        contentVersionService.bumpAndEvict();
        log.info("新建公告 id={} title={} pinned={} enabled={}", n.getId(), n.getTitle(), n.getPinned(), n.getEnabled());
        return get(n.getId());
    }

    public NoticeVO update(Long id, NoticeSaveReq req) {
        Notice n = require(id);
        validate(req);
        applyReq(n, req);
        noticeMapper.updateById(n);
        contentVersionService.bumpAndEvict();
        log.info("保存公告 id={} title={} pinned={} enabled={}", n.getId(), n.getTitle(), n.getPinned(), n.getEnabled());
        return get(id);
    }

    // ---------- 内部工具 ----------

    private Notice require(Long id) {
        Notice n = noticeMapper.selectById(id);
        if (n == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "公告不存在");
        }
        return n;
    }

    private void validate(NoticeSaveReq req) {
        if (req == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请求体不能为空");
        }
        if (req.title() == null || req.title().isBlank() || req.title().trim().length() > 128) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请填写标题（不超过 128 字）");
        }
        if (req.body() == null || req.body().isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请填写正文");
        }
        if (req.startAt() != null && req.endAt() != null && !req.endAt().isAfter(req.startAt())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "生效结束时间必须晚于开始时间");
        }
    }

    private void applyReq(Notice n, NoticeSaveReq req) {
        n.setTitle(req.title().trim());
        n.setBody(req.body());
        if (req.pinned() != null) n.setPinned(req.pinned());
        if (req.enabled() != null) n.setEnabled(req.enabled());
        n.setStartAt(toUtc(req.startAt()));
        n.setEndAt(toUtc(req.endAt()));
        n.setPublishedAt(toUtc(req.publishedAt()));
    }

    private NoticeVO toVO(Notice n) {
        return new NoticeVO(n.getId(), n.getTitle(), n.getBody(), n.getPinned(), n.getEnabled(),
                toOffset(n.getStartAt()), toOffset(n.getEndAt()), toOffset(n.getPublishedAt()),
                toOffset(n.getCreatedAt()), toOffset(n.getUpdatedAt()));
    }

    private static LocalDateTime toUtc(OffsetDateTime t) {
        return t == null ? null : t.withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    private static OffsetDateTime toOffset(LocalDateTime t) {
        return t == null ? null : t.atOffset(ZoneOffset.UTC);
    }
}
