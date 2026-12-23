package com.example.kaoyankg.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 评分数据传输对象
 * 用于前后端评分数据的交互
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RatingDTO {

    /**
     * 评分记录唯一标识
     */
    private Long id;

    /**
     * 用户标识（可能是ID或用户名）
     */
    private String userId;

    /**
     * 学校名称
     */
    private String schoolName;

    /**
     * 学校代码（用于构建planKey）
     */
    private String schoolCode;

    /**
     * 招生方向唯一标识（planKey格式：学校代码:专业代码:研究方向）
     */
    private String planKey;

    /**
     * 评分（1-5分）
     */
    private Integer rating;

    /**
     * 学校层次
     */
    private String level;

    /**
     * 评分子类型（可选：teaching教学质量、research科研、employment就业、environment环境）
     */
    private String ratingType;

    /**
     * 用户点评
     */
    private String comment;

    /**
     * 评分时间
     */
    private String createTime;

    /**
     * 更新时间
     */
    private String updateTime;
}
