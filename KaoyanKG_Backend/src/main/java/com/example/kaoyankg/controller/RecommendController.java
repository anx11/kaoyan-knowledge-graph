package com.example.kaoyankg.controller;

import com.example.kaoyankg.dto.RecommendResultDTO;
import com.example.kaoyankg.service.RecommendService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api")
public class RecommendController {

    @Autowired
    private RecommendService recommendService;

    /**
     * 考研智能推荐接口
     *
     * @param targetMajor    目标专业（如"计算机"）
     * @param targetProvince 目标省份
     * @param targetLevel    目标层次（985/211）
     * @param userScore      用户预估分数
     * @param excludeMath1  是否排除数学一（true=只要不考数学一的）
     * @param targetSubjects 指定专业课（如"408"）
     * @param userId         当前登录用户ID（可为null）
     * @return 推荐结果
     */
    @GetMapping("/recommend")
    public ResponseEntity<Map<String, Object>> recommend(
            @RequestParam(value = "targetMajor", required = false, defaultValue = "计算机") String targetMajor,
            @RequestParam(value = "targetProvince", required = false) String targetProvince,
            @RequestParam(value = "targetLevel", required = false) String targetLevel,
            @RequestParam(value = "userScore") int userScore,
            @RequestParam(value = "excludeMath1", required = false, defaultValue = "false") boolean excludeMath1,
            @RequestParam(value = "targetSubjects", required = false) String targetSubjects,
            @RequestParam(value = "userId", required = false) Long userId) {

        Map<String, Object> response = new HashMap<>();
        try {
            List<RecommendResultDTO> results = recommendService.recommend(
                    targetMajor, targetProvince, targetLevel, userScore, excludeMath1, targetSubjects, userId);

            response.put("success", true);
            response.put("data", results);
            response.put("count", results.size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "推荐失败：" + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 切换收藏状态接口
     *
     * @param userId  用户ID
     * @param planKey 计划唯一标识
     * @return 操作结果
     */
    @PostMapping("/favorite/toggle")
    public ResponseEntity<Map<String, Object>> toggleFavorite(
            @RequestParam Long userId,
            @RequestParam String planKey) {

        Map<String, Object> response = new HashMap<>();
        try {
            boolean isNowFavorited = recommendService.toggleFavorite(userId, planKey);
            response.put("success", true);
            response.put("isFavorite", isNowFavorited);
            response.put("message", isNowFavorited ? "收藏成功" : "已取消收藏");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "操作失败：" + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 获取我的收藏列表
     *
     * @param userId 用户ID
     * @return 收藏列表
     */
    @GetMapping("/favorite/list")
    public ResponseEntity<Map<String, Object>> getMyFavorites(
            @RequestParam Long userId) {

        Map<String, Object> response = new HashMap<>();
        try {
            List<RecommendResultDTO> favorites = recommendService.getMyFavorites(userId);
            response.put("success", true);
            response.put("data", favorites);
            response.put("count", favorites.size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "获取收藏列表失败：" + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
}
