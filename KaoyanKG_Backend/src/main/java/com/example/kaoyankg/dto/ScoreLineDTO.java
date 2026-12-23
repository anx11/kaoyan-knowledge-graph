package com.example.kaoyankg.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ScoreLineDTO {

    /** 年份 */
    private Integer year;

    /** 录取分数线 */
    private Integer score;

    /** 最高分 */
    private Integer maxScore;

    /** 最低分 */
    private Integer minScore;

    /** 平均分 */
    private Integer avgScore;

    /** 录取人数 */
    private Integer enrollCount;

    /** 分数线类型 */
    private String type;
}
