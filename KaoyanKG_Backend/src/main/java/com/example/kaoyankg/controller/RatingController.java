package com.example.kaoyankg.controller;

import com.example.kaoyankg.dto.RatingDTO;
import com.example.kaoyankg.dto.Result;
import com.example.kaoyankg.entity.sql.SqlUser;
import com.example.kaoyankg.repository.sql.SqlUserRepository;
import com.example.kaoyankg.service.RatingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 评分控制器
 * 支持 userId（MySQL用户ID）或 username 进行操作
 */
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/rating")
public class RatingController {

    @Autowired
    private RatingService ratingService;

    @Autowired
    private SqlUserRepository sqlUserRepository;

    /**
     * 添加或更新评分
     */
    @PostMapping("/add")
    public ResponseEntity<Result<RatingDTO>> addRating(@RequestBody Map<String, Object> request) {
        try {
            Long userId = resolveUserId(request);
            String schoolName = getStringValue(request.get("schoolName"));
            String schoolCode = getStringValue(request.get("schoolCode"));
            String planKey = getStringValue(request.get("planKey"));
            Integer rating = getIntValue(request.get("rating"));
            String comment = getStringValue(request.get("comment"));
            String ratingType = getStringValue(request.get("ratingType"));

            if (userId == null) {
                return ResponseEntity.ok(Result.error("用户ID不能为空"));
            }
            if (schoolName == null || schoolName.trim().isEmpty()) {
                return ResponseEntity.ok(Result.error("学校名称不能为空"));
            }
            if (rating == null || rating < 1 || rating > 5) {
                return ResponseEntity.ok(Result.error("评分必须在1-5之间"));
            }

            RatingDTO result = ratingService.addOrUpdateRating(
                    userId, schoolName, schoolCode, planKey, rating, comment, ratingType);

            return ResponseEntity.ok(Result.success("评分保存成功", result));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.ok(Result.error(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Result.error("评分保存失败: " + e.getMessage()));
        }
    }

    /**
     * 获取用户的评分列表
     * 支持 userId 或 username 参数
     */
    @GetMapping("/list")
    public ResponseEntity<Result<List<RatingDTO>>> getUserRatings(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String username) {
        try {
            // 如果没有 userId，尝试通过 username 查找
            if (userId == null && username != null && !username.trim().isEmpty()) {
                SqlUser user = sqlUserRepository.findByUsername(username.trim()).orElse(null);
                if (user != null) {
                    userId = user.getId();
                }
            }

            if (userId == null) {
                return ResponseEntity.ok(Result.error("用户ID不能为空"));
            }

            List<RatingDTO> ratings = ratingService.getUserRatings(userId);
            return ResponseEntity.ok(Result.success("查询成功", ratings));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.ok(Result.error(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Result.error("查询失败: " + e.getMessage()));
        }
    }

    /**
     * 获取用户对指定学校的评分
     */
    @GetMapping("/detail")
    public ResponseEntity<Result<RatingDTO>> getUserSchoolRating(
            @RequestParam Long userId,
            @RequestParam String schoolCode) {
        try {
            RatingDTO rating = ratingService.getUserSchoolRating(userId, schoolCode);
            if (rating == null) {
                return ResponseEntity.ok(Result.success("暂无评分", null));
            }
            return ResponseEntity.ok(Result.success("查询成功", rating));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.ok(Result.error(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Result.error("查询失败: " + e.getMessage()));
        }
    }

    /**
     * 删除用户的评分记录
     * 支持 userId 或 username 参数
     */
    @PostMapping("/delete")
    public ResponseEntity<Result<Boolean>> deleteRating(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String username,
            @RequestParam String schoolName) {
        try {
            // 如果没有 userId，尝试通过 username 查找
            if (userId == null && username != null && !username.trim().isEmpty()) {
                SqlUser user = sqlUserRepository.findByUsername(username.trim()).orElse(null);
                if (user != null) {
                    userId = user.getId();
                }
            }

            if (userId == null) {
                return ResponseEntity.ok(Result.error("用户ID不能为空"));
            }

            boolean success = ratingService.deleteRating(userId, schoolName);
            if (success) {
                return ResponseEntity.ok(Result.success("删除成功", true));
            } else {
                return ResponseEntity.ok(Result.error("删除失败或记录不存在"));
            }
        } catch (IllegalArgumentException e) {
            return ResponseEntity.ok(Result.error(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Result.error("删除失败: " + e.getMessage()));
        }
    }

    /**
     * 更新评分（兼容前端接口）
     */
    @PostMapping("/update")
    public ResponseEntity<Result<RatingDTO>> updateRating(@RequestBody Map<String, Object> request) {
        return addRating(request);
    }

    /**
     * 获取学校的平均评分
     */
    @GetMapping("/average")
    public ResponseEntity<Result<Double>> getSchoolAverageRating(@RequestParam String schoolCode) {
        try {
            Double avgRating = ratingService.getSchoolAverageRating(schoolCode);
            return ResponseEntity.ok(Result.success("查询成功", avgRating));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.ok(Result.error(e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Result.error("查询失败: " + e.getMessage()));
        }
    }

    // ========== 管理接口 ==========

    /**
     * 统计乱码评分记录数量
     */
    @GetMapping("/admin/count-garbled")
    public ResponseEntity<Result<Map<String, Long>>> countGarbled() {
        try {
            long garbledRatings = ratingService.countGarbledRatings();
            long garbledFavorites = ratingService.countGarbledFavorites();
            Map<String, Long> result = Map.of(
                    "garbledRatings", garbledRatings,
                    "garbledFavorites", garbledFavorites
            );
            return ResponseEntity.ok(Result.success("统计成功", result));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Result.error("统计失败: " + e.getMessage()));
        }
    }

    /**
     * 删除乱码评分记录
     */
    @DeleteMapping("/admin/delete-garbled")
    public ResponseEntity<Result<Long>> deleteGarbledRatings() {
        try {
            long deletedCount = ratingService.deleteGarbledRatings();
            return ResponseEntity.ok(Result.success("删除成功，共删除 " + deletedCount + " 条乱码评分记录", deletedCount));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Result.error("删除失败: " + e.getMessage()));
        }
    }

    /**
     * 删除乱码学校节点（没有code的学校，通常是评分时错误创建的）
     */
    @DeleteMapping("/admin/delete-garbled-schools")
    public ResponseEntity<Result<Long>> deleteGarbledSchools() {
        try {
            long deletedCount = ratingService.deleteGarbledSchools();
            return ResponseEntity.ok(Result.success("删除成功，共删除 " + deletedCount + " 个乱码学校节点", deletedCount));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Result.error("删除失败: " + e.getMessage()));
        }
    }

    /**
     * 统计需要清理的乱码学校节点数量
     */
    @GetMapping("/admin/count-garbled-schools")
    public ResponseEntity<Result<Long>> countGarbledSchools() {
        try {
            long count = ratingService.countGarbledSchools();
            return ResponseEntity.ok(Result.success("统计成功", count));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Result.error("统计失败: " + e.getMessage()));
        }
    }

    /**
     * 备份并删除乱码学校节点
     * 将数据导出到JSON文件，然后删除乱码学校节点
     */
    @PostMapping("/admin/backup-and-delete-garbled")
    public ResponseEntity<Result<Map<String, Object>>> backupAndDeleteGarbled(
            @RequestParam(required = false, defaultValue = "") String backupPath) {
        try {
            // 默认备份路径
            if (backupPath == null || backupPath.trim().isEmpty()) {
                backupPath = System.getProperty("user.home") + "/Desktop/garbled_schools_backup_" +
                           java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".json";
            }

            // 导出数据
            String jsonData = ratingService.exportGarbledSchoolsAsJson();

            // 保存到文件
            java.nio.file.Files.writeString(
                java.nio.file.Paths.get(backupPath),
                jsonData,
                java.nio.charset.StandardCharsets.UTF_8
            );

            // 删除乱码数据
            long deletedCount = ratingService.deleteGarbledSchools();

            Map<String, Object> result = new java.util.HashMap<>();
            result.put("backupFile", backupPath);
            result.put("deletedCount", deletedCount);
            result.put("timestamp", java.time.LocalDateTime.now().toString());

            return ResponseEntity.ok(Result.success("备份成功并已删除乱码数据", result));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Result.error("操作失败: " + e.getMessage()));
        }
    }

    // ========== 工具方法 ==========

    /**
     * 从请求中解析用户ID
     * 优先使用 userId，如果没有则尝试通过 username 查找
     */
    private Long resolveUserId(Map<String, Object> request) {
        // 1. 尝试直接获取 userId
        Long userId = getLongValue(request.get("userId"));
        if (userId != null) {
            return userId;
        }

        // 2. 尝试通过 username 查找
        String username = getStringValue(request.get("username"));
        if (username != null && !username.trim().isEmpty()) {
            SqlUser user = sqlUserRepository.findByUsername(username.trim()).orElse(null);
            if (user != null) {
                return user.getId();
            }
        }

        return null;
    }

    private String getStringValue(Object value) {
        if (value == null) return null;
        String str = value.toString();
        return str.isEmpty() ? null : str;
    }

    private Long getLongValue(Object value) {
        if (value == null) return null;
        if (value instanceof Long) return (Long) value;
        if (value instanceof Integer) return ((Integer) value).longValue();
        if (value instanceof String) {
            try {
                return Long.parseLong((String) value);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    private Integer getIntValue(Object value) {
        if (value == null) return null;
        if (value instanceof Integer) return (Integer) value;
        if (value instanceof Long) return ((Long) value).intValue();
        if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }
}
