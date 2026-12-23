package com.example.kaoyankg.dto;

import lombok.Data;

/**
 * 专业热度排行 DTO
 */
@Data
public class HotMajorDTO {
    /** 专业名称 */
    private String majorName;

    /** 开设该专业的院校数量 */
    private Integer schoolCount;

    /** 该专业的招生方向数量 */
    private Integer planCount;
}
