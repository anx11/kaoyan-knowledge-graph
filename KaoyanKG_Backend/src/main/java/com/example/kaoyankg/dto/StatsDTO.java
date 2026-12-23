package com.example.kaoyankg.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 全站统计数据传输对象
 * 用于 Dashboard 首页的数据概览
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StatsDTO {

    /**
     * 收录院校总数
     */
    private Long schoolCount;

    /**
     * 收录专业总数
     */
    private Long majorCount;

    /**
     * 招生方向总数
     */
    private Long planCount;

    /**
     * 全站收藏总数
     */
    private Long favoriteCount;

    /**
     * 全站评分总数
     */
    private Long ratingCount;

    /**
     * 注册用户总数
     */
    private Long userCount;

    /**
     * 各省份院校分布
     */
    private java.util.List<ProvinceStatDTO> provinceStats;

    /**
     * 热门专业排行
     */
    private java.util.List<MajorHotDTO> hotMajors;

    /**
     * 院校好评榜（按平均评分排序）
     */
    private java.util.List<SchoolRatingDTO> topRatedSchools;

    /**
     * 院校收藏榜（按收藏数排序）
     */
    private java.util.List<SchoolFavoriteDTO> topFavoriteSchools;

    /**
     * 省份统计DTO
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProvinceStatDTO {
        private String province;
        private Long schoolCount;
    }

    /**
     * 专业热度DTO
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MajorHotDTO {
        private String majorName;
        private Long schoolCount;
        private Long planCount;
    }

    /**
     * 院校评分DTO
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SchoolRatingDTO {
        private String schoolName;
        private String schoolCode;
        private Double avgRating;
        private Long ratingCount;
    }

    /**
     * 院校收藏DTO
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SchoolFavoriteDTO {
        private String schoolName;
        private String schoolCode;
        private Long favoriteCount;
    }
}
