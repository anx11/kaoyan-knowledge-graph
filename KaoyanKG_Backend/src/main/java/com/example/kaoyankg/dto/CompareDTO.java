package com.example.kaoyankg.dto;

import lombok.Data;

/**
 * 院校对比数据传输对象
 */
@Data
public class CompareDTO {
    
    private String schoolName;
    private String schoolCode;
    private String province;
    private String level;
    
    // 专业招生数据（如果传了 majorName）
    private Integer majorAdmissionCount;
    private Double avgScoreLine;
    
    // 全局评分数据
    private Double avgRating;
    private Integer ratingCount;
    
    // 全局收藏数据
    private Integer favoriteCount;
}
