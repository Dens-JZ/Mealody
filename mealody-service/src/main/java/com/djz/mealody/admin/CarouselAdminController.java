package com.djz.mealody.admin;

import com.djz.mealody.common.Result;
import com.djz.mealody.post.CarouselService;
import com.djz.mealody.post.dto.CarouselSaveReq;
import com.djz.mealody.post.dto.CarouselSlotVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 后台轮播位接口（09 §七：GET/PUT /api/admin/carousel，整表保存） */
@RestController
@RequestMapping("/api/admin/carousel")
@RequiredArgsConstructor
public class CarouselAdminController {

    private final CarouselService carouselService;

    @GetMapping
    public Result<List<CarouselSlotVO>> list() {
        return Result.ok(carouselService.list());
    }

    @PutMapping
    public Result<List<CarouselSlotVO>> save(@RequestBody CarouselSaveReq req) {
        return Result.ok(carouselService.saveAll(req));
    }
}
