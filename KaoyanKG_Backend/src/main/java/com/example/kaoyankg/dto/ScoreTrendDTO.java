package com.example.kaoyankg.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.List;

/**
 * 历年分数线趋势图 DTO
 * 用于 ECharts 折线图展示
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ScoreTrendDTO {

    /** 学校名称 */
    private String schoolName;

    /** 专业名称 */
    private String majorName;

    /** 招生方向 */
    private String direction;

    /** 历年分数线数据 */
    private List<ScoreDataPoint> historyScores;

    /** 历年招生人数数据 */
    private List<AdmissionDataPoint> historyAdmissions;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ScoreDataPoint {
        private Integer year;
        private Integer score;
        private String type;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AdmissionDataPoint {
        private Integer year;
        private Integer count;
    }
}
