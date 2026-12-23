package com.example.kaoyankg.controller;

import com.example.kaoyankg.dto.RecommendRequest;
import com.example.kaoyankg.dto.RecommendResponse;
import com.example.kaoyankg.dto.Result;
import com.example.kaoyankg.service.RecommendationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recommendation")
@CrossOrigin(origins = "*")
public class RecommendationController {

    @Autowired
    private RecommendationService recommendationService;

    /**
     * 构建用户画像
     */
    @PostMapping("/profile")
    public Result<Void> buildProfile(@RequestBody RecommendRequest request) {
        recommendationService.buildUserProfile(
            request.getUserId(),
            request.getProvince(),
            request.getMajor()
        );
        return Result.success("画像构建成功", null);
    }

    /**
     * 获取高校推荐
     */
    @PostMapping("/universities")
    public Result<List<RecommendResponse>> recommendUniversities(
            @RequestParam Long userId,
            @RequestParam Integer score) {
        List<RecommendResponse> recommendations =
            recommendationService.getRecommendations(userId, score);
        return Result.success("查询成功", recommendations);
    }

    /**
     * 获取当前画像
     */
    @GetMapping("/profile/{userId}")
    public Result<Object> getProfile(@PathVariable Long userId) {
        return Result.success("查询成功", recommendationService.getUserProfile(userId));
    }

    /**
     * 清除用户画像
     */
    @DeleteMapping("/profile/{userId}")
    public Result<Void> clearProfile(@PathVariable Long userId) {
        recommendationService.clearProfile(userId);
        return Result.success("画像已清除", null);
    }
}
