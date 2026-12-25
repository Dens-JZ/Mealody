package com.djz.mealody.post;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.djz.mealody.common.BizException;
import com.djz.mealody.common.ErrorCode;
import com.djz.mealody.content.ContentVersionService;
import com.djz.mealody.post.dto.CarouselSaveReq;
import com.djz.mealody.post.dto.CarouselSlotVO;
import com.djz.mealody.post.entity.CarouselSlot;
import com.djz.mealody.post.entity.Post;
import com.djz.mealody.post.mapper.CarouselSlotMapper;
import com.djz.mealody.post.mapper.PostMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 轮播位管理（09 §七 GET/PUT /api/admin/carousel）：
 * 保存为整表覆盖；展示字段来自绑定帖子。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CarouselService {

    private final CarouselSlotMapper carouselSlotMapper;
    private final PostMapper postMapper;
    private final ContentVersionService contentVersionService;

    public List<CarouselSlotVO> list() {
        List<CarouselSlot> slots = carouselSlotMapper.selectList(new LambdaQueryWrapper<CarouselSlot>()
                .orderByAsc(CarouselSlot::getSort, CarouselSlot::getId));
        List<CarouselSlotVO> out = new ArrayList<>();
        for (CarouselSlot s : slots) {
            Post p = postMapper.selectById(s.getPostId());
            if (p == null || p.getDeletedAt() != null) {
                // 帖子已删则轮播位作废，不返回
                continue;
            }
            out.add(new CarouselSlotVO(s.getId(), s.getPostId(), s.getSort(), s.getEnabled(),
                    p.getTitle(), p.getSubtitle(), p.getEmoji(), p.getColumnName(), p.getStatus()));
        }
        return out;
    }

    /** 整表保存：先清空再按提交顺序写入；空列表 = 清空轮播 */
    @Transactional
    public List<CarouselSlotVO> saveAll(CarouselSaveReq req) {
        List<CarouselSaveReq.Slot> slots = req == null ? null : req.slots();
        if (slots == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请求体缺少 slots");
        }
        for (CarouselSaveReq.Slot s : slots) {
            if (s == null || s.postId() == null) {
                throw new BizException(ErrorCode.PARAM_INVALID, "轮播位的 postId 不能为空");
            }
            Post p = postMapper.selectById(s.postId());
            if (p == null || p.getDeletedAt() != null) {
                throw new BizException(ErrorCode.PARAM_INVALID, "帖子不存在：id=" + s.postId());
            }
        }
        carouselSlotMapper.delete(null);
        for (int i = 0; i < slots.size(); i++) {
            CarouselSaveReq.Slot s = slots.get(i);
            CarouselSlot slot = new CarouselSlot();
            slot.setPostId(s.postId());
            slot.setSort(s.sort() == null ? i + 1 : s.sort());
            slot.setEnabled(s.enabled() == null ? Boolean.TRUE : s.enabled());
            carouselSlotMapper.insert(slot);
        }
        contentVersionService.bumpAndEvict();
        List<Long> postIds = new ArrayList<>();
        for (CarouselSaveReq.Slot s : slots) {
            postIds.add(s.postId());
        }
        log.info("轮播整表保存：共 {} 个槽位，postIds={}", slots.size(), postIds);
        return list();
    }
}
