package com.example.kaoyankg.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecommendResponse {

    private String universityId;      // 大学ID（使用 elementId）
    private String universityName;    // 大学名称
    private String province;          // 所在省份
    private String major;             // 目标专业
    private Integer minScore;         // 最低分数线
    private Integer planCount;        // 招生计划数
    private String level;             // 985/211 标识
    private Double matchScore;        // 匹配度得分
    private Double trendScore;        // 历年分数线趋势得分
    private Double totalScore;        // 综合得分
    private List<HistoryScore> historyScores;  // 历年分数线

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HistoryScore {
        private Integer year;
        private Integer score;
    }
}
