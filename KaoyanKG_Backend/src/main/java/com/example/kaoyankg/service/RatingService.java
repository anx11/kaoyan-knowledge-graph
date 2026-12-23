package com.example.kaoyankg.service;

import com.example.kaoyankg.dto.RatingDTO;
import com.example.kaoyankg.repository.RatingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 评分业务逻辑层
 * 使用 userId（MySQL用户ID）进行操作
 */
@Service
public class RatingService {

    @Autowired
    private RatingRepository ratingRepository;

    /**
     * 添加或更新评分
     */
    public RatingDTO addOrUpdateRating(Long userId, String schoolName, String schoolCode,
                                      String planKey, Integer rating, String comment, String ratingType) {
        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        if (schoolName == null || schoolName.trim().isEmpty()) {
            throw new IllegalArgumentException("学校名称不能为空");
        }
        if (rating == null || rating < 1 || rating > 5) {
            throw new IllegalArgumentException("评分必须在1-5之间");
        }

        return ratingRepository.saveRating(userId, schoolName, schoolCode, planKey, rating, comment, ratingType);
    }

    /**
     * 获取用户的所有评分记录
     */
    public List<RatingDTO> getUserRatings(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        return ratingRepository.findByUserId(userId);
    }

    /**
     * 获取用户对指定学校的评分
     */
    public RatingDTO getUserSchoolRating(Long userId, String schoolCode) {
        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        if (schoolCode == null || schoolCode.trim().isEmpty()) {
            throw new IllegalArgumentException("学校代码不能为空");
        }

        return ratingRepository.findByUserIdAndSchoolCode(userId, schoolCode).orElse(null);
    }

    /**
     * 删除用户的评分记录
     */
    public boolean deleteRating(Long userId, String schoolName) {
        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        if (schoolName == null || schoolName.trim().isEmpty()) {
            throw new IllegalArgumentException("学校名称不能为空");
        }

        return ratingRepository.deleteRating(userId, schoolName);
    }

    /**
     * 获取学校的平均评分
     */
    public Double getSchoolAverageRating(String schoolCode) {
        if (schoolCode == null || schoolCode.trim().isEmpty()) {
            throw new IllegalArgumentException("学校代码不能为空");
        }

        return ratingRepository.getAverageRating(schoolCode);
    }

    /**
     * 获取学校的评分总数
     */
    public Long getSchoolRatingCount(String schoolCode) {
        if (schoolCode == null || schoolCode.trim().isEmpty()) {
            throw new IllegalArgumentException("学校代码不能为空");
        }

        return ratingRepository.getRatingCount(schoolCode);
    }

    // ========== 清理乱码数据 ==========

    /**
     * 统计乱码评分记录数量
     */
    public long countGarbledRatings() {
        return ratingRepository.countGarbledRatings();
    }

    /**
     * 删除乱码评分记录
     */
    public long deleteGarbledRatings() {
        return ratingRepository.deleteGarbledRatings();
    }

    /**
     * 统计乱码收藏记录数量
     */
    public long countGarbledFavorites() {
        return ratingRepository.countGarbledFavorites();
    }

    /**
     * 删除乱码收藏记录
     */
    public long deleteGarbledFavorites() {
        return ratingRepository.deleteGarbledFavorites();
    }

    /**
     * 删除乱码学校节点及其关联的评分和收藏关系
     * 这些是用户评分时错误创建的非真实学校
     */
    public long deleteGarbledSchools() {
        return ratingRepository.deleteGarbledSchools();
    }

    /**
     * 统计需要清理的乱码学校节点数量
     */
    public long countGarbledSchools() {
        return ratingRepository.countGarbledSchools();
    }

    /**
     * 导出乱码学校数据
     */
    public String exportGarbledSchoolsAsJson() {
        return ratingRepository.exportGarbledSchoolsAsJson();
    }
}
