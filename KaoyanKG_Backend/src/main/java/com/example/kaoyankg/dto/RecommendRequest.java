package com.example.kaoyankg.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecommendRequest {

    private Long userId;    // MySQL 用户ID
    private String province; // 目标省份
    private String major;    // 目标专业
    private Integer score;   // 预估分数
}
