package com.djz.mealody.content;

import com.djz.mealody.content.mapper.ContentMetaMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 内容发布后的版本递增 + 缓存失效（09 §七、03 §5.6）：
 * 菜谱 / 字典 / 帖子 / 轮播 / 公告 任一发布类写操作成功后调用。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContentVersionService {

    /** 03 §6.4 约定的三个内容缓存键 */
    private static final List<String> CACHE_KEYS =
            List.of("mealody:content_version", "mealody:dict", "mealody:bootstrap");

    private final ContentMetaMapper contentMetaMapper;
    private final StringRedisTemplate redis;

    public void bumpAndEvict() {
        contentMetaMapper.bumpVersion();
        log.info("内容版本 content_version +1，清理内容缓存（bootstrap / dict / content_version）");
        // 缓存删除失败不影响业务写入；缓存没有更新时读接口会回源 MySQL（09 §八）
        try {
            redis.delete(CACHE_KEYS);
        } catch (Exception e) {
            log.warn("内容版本已递增，但删除 Redis 缓存失败：{}", e.getMessage());
        }
    }
}
