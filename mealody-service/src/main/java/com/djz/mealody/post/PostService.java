package com.djz.mealody.post;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.djz.mealody.common.BizException;
import com.djz.mealody.common.ErrorCode;
import com.djz.mealody.common.PageResult;
import com.djz.mealody.content.ContentVersionService;
import com.djz.mealody.post.dto.PostListItem;
import com.djz.mealody.post.dto.PostSaveReq;
import com.djz.mealody.post.dto.PostVO;
import com.djz.mealody.post.entity.Post;
import com.djz.mealody.post.mapper.PostMapper;
import com.djz.mealody.recipe.entity.Recipe;
import com.djz.mealody.recipe.mapper.RecipeMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Pattern;

/**
 * 后台帖子管理（10 §4.5、09 §七）：
 * 简单 Markdown 正文，禁止外链（D29）；关联菜谱 P0；保存为已发布时递增内容版本。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PostService {

    private static final String ST_DRAFT = "draft";
    private static final String ST_PUBLISHED = "published";
    /** 任何 http(s) 链接一律拒绝 */
    private static final Pattern URL_PATTERN = Pattern.compile("(?i)https?://");
    /** Markdown 链接语法 [文字](目标) 也拒绝 */
    private static final Pattern MD_LINK_PATTERN = Pattern.compile("\\[[^\\]]*\\]\\([^)]*\\)");

    private final PostMapper postMapper;
    private final RecipeMapper recipeMapper;
    private final ObjectMapper objectMapper;
    private final ContentVersionService contentVersionService;

    public PageResult<PostListItem> list(String status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = size <= 0 ? 20 : Math.min(size, 100);
        LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<Post>()
                .isNull(Post::getDeletedAt)
                .eq(status != null && !status.isBlank(), Post::getStatus, status)
                .orderByDesc(Post::getUpdatedAt)
                .orderByDesc(Post::getId);
        Page<Post> p = postMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        List<PostListItem> rows = p.getRecords().stream().map(this::toListItem).toList();
        return new PageResult<>(p.getTotal(), safePage, safeSize, rows);
    }

    public PostVO get(Long id) {
        return toVO(requireAlive(id));
    }

    public PostVO create(PostSaveReq req) {
        validate(req);
        Post p = new Post();
        applyReq(p, req);
        p.setStatus(ST_PUBLISHED.equals(req.status()) ? ST_PUBLISHED : ST_DRAFT);
        postMapper.insert(p);
        if (ST_PUBLISHED.equals(p.getStatus())) {
            contentVersionService.bumpAndEvict();
        }
        log.info("新建帖子 id={} title={} status={} 关联菜谱={}", p.getId(), p.getTitle(), p.getStatus(), req.relatedRecipeIds());
        return get(p.getId());
    }

    public PostVO update(Long id, PostSaveReq req) {
        Post p = requireAlive(id);
        validate(req);
        boolean wasPublished = ST_PUBLISHED.equals(p.getStatus());
        applyReq(p, req);
        if (req.status() != null && !req.status().isBlank()) {
            p.setStatus(ST_PUBLISHED.equals(req.status()) ? ST_PUBLISHED : ST_DRAFT);
        }
        postMapper.updateById(p);
        boolean nowPublished = ST_PUBLISHED.equals(p.getStatus());
        if (wasPublished || nowPublished) {
            contentVersionService.bumpAndEvict();
        }
        log.info("保存帖子 id={} title={} status={}（原已发布={}）", p.getId(), p.getTitle(), p.getStatus(), wasPublished);
        return get(id);
    }

    // ---------- 内部工具 ----------

    private Post requireAlive(Long id) {
        Post p = postMapper.selectById(id);
        if (p == null || p.getDeletedAt() != null) {
            throw new BizException(ErrorCode.NOT_FOUND, "帖子不存在");
        }
        return p;
    }

    private void validate(PostSaveReq req) {
        if (req == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请求体不能为空");
        }
        if (req.title() == null || req.title().isBlank() || req.title().trim().length() > 128) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请填写标题（不超过 128 字）");
        }
        String md = req.bodyMarkdown();
        if (md != null && !md.isBlank()) {
            if (URL_PATTERN.matcher(md).find() || MD_LINK_PATTERN.matcher(md).find()) {
                throw new BizException(ErrorCode.PARAM_INVALID, "正文不允许包含外链或 http(s):// 地址（D29）");
            }
        }
        if (req.relatedRecipeIds() != null) {
            for (Long rid : req.relatedRecipeIds()) {
                if (rid == null) {
                    throw new BizException(ErrorCode.PARAM_INVALID, "关联菜谱 id 不能为空");
                }
                Recipe r = recipeMapper.selectById(rid);
                if (r == null || r.getDeletedAt() != null) {
                    throw new BizException(ErrorCode.PARAM_INVALID, "关联菜谱不存在：id=" + rid);
                }
            }
        }
    }

    private void applyReq(Post p, PostSaveReq req) {
        p.setColumnName(req.columnName());
        p.setTitle(req.title().trim());
        p.setSubtitle(req.subtitle());
        p.setByline(req.byline());
        p.setEmoji(req.emoji());
        p.setCoverImageUrl(req.coverImageUrl());
        p.setCoverStyle(req.coverStyle());
        p.setBodyMarkdown(req.bodyMarkdown());
        p.setRelatedRecipeIds(toJson(req.relatedRecipeIds() == null ? List.of() : req.relatedRecipeIds()));
    }

    private PostVO toVO(Post p) {
        return new PostVO(
                p.getId(), p.getColumnName(), p.getTitle(), p.getSubtitle(), p.getByline(),
                p.getEmoji(), p.getCoverImageUrl(), p.getCoverStyle(), p.getBodyMarkdown(),
                parseIds(p.getRelatedRecipeIds()), p.getStatus(), p.getCreatedAt(), p.getUpdatedAt());
    }

    private PostListItem toListItem(Post p) {
        return new PostListItem(p.getId(), p.getColumnName(), p.getTitle(), p.getSubtitle(),
                p.getEmoji(), p.getStatus(), p.getUpdatedAt());
    }

    private String toJson(Object o) {
        try {
            return objectMapper.writeValueAsString(o);
        } catch (Exception e) {
            throw new BizException(ErrorCode.SERVER_ERROR, "数据序列化失败");
        }
    }

    private List<Long> parseIds(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<Long>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
