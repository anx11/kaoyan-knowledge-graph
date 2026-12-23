package com.example.kaoyankg.dto;

import lombok.Data;

/**
 * 学校详情 DTO
 * 用于 SchoolDetail.vue 三段式布局
 */
@Data
public class SchoolDetailDTO {

    /** 学校名称 */
    private String schoolName;

    /** 所在省份 */
    private String province;

    /** 学校详细介绍 */
    private String description;

    /** 该校所有招生专业列表 */
    private java.util.List<MajorPlanDTO> majors;
}
