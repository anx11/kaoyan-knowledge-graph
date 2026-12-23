package com.example.kaoyankg.controller;

import com.example.kaoyankg.dto.Result;
import com.example.kaoyankg.dto.StatsDTO;
import com.example.kaoyankg.service.StatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 全站统计控制器
 * 提供 Dashboard 数据统计的 REST API
 */
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/stats")
public class StatsController {

    @Autowired
    private StatsService statsService;

    /**
     * 获取全站统计数据
     * 包含院校、专业、收藏、评分、用户等各项指标
     * 以及省份分布、热门专业、好评榜、收藏榜等排行数据
     *
     * @return 全站统计数据
     */
    @GetMapping
    public ResponseEntity<Result<StatsDTO>> getStats() {
        try {
            StatsDTO stats = statsService.getStats();
            return ResponseEntity.ok(Result.success("查询成功", stats));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Result.error("查询失败: " + e.getMessage()));
        }
    }

    /**
     * 获取简单统计数据
     * 仅返回核心指标，不包含排行等附加数据
     *
     * @return 简单统计数据
     */
    @GetMapping("/simple")
    public ResponseEntity<Result<Map<String, Object>>> getSimpleStats() {
        try {
            Map<String, Object> stats = statsService.getSimpleStats();
            return ResponseEntity.ok(Result.success("查询成功", stats));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Result.error("查询失败: " + e.getMessage()));
        }
    }
}
