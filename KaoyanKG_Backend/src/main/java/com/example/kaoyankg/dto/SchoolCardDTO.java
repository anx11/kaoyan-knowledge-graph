package com.example.kaoyankg.dto;

import lombok.Data;

import java.util.List;

/**
 * 右侧学校卡片数据
 */
@Data
public class SchoolCardDTO {

    private String schoolId;
    private String schoolName;
    private String province;
    private List<MajorDetailDTO> majors;
}
