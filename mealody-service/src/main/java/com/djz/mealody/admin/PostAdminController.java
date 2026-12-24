package com.djz.mealody.admin;

import com.djz.mealody.common.PageResult;
import com.djz.mealody.common.Result;
import com.djz.mealody.post.PostService;
import com.djz.mealody.post.dto.PostListItem;
import com.djz.mealody.post.dto.PostSaveReq;
import com.djz.mealody.post.dto.PostVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 后台帖子接口（09 §七：GET/POST /api/admin/posts、GET/PUT /api/admin/posts/{id}） */
@RestController
@RequestMapping("/api/admin/posts")
@RequiredArgsConstructor
public class PostAdminController {

    private final PostService postService;

    @GetMapping
    public Result<PageResult<PostListItem>> list(@RequestParam(required = false) String status,
                                                 @RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return Result.ok(postService.list(status, page, size));
    }

    @PostMapping
    public Result<PostVO> create(@RequestBody PostSaveReq req) {
        return Result.ok(postService.create(req));
    }

    @GetMapping("/{id}")
    public Result<PostVO> get(@PathVariable Long id) {
        return Result.ok(postService.get(id));
    }

    @PutMapping("/{id}")
    public Result<PostVO> update(@PathVariable Long id, @RequestBody PostSaveReq req) {
        return Result.ok(postService.update(id, req));
    }
}
