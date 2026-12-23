package com.example.kaoyankg.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.neo4j.core.schema.GeneratedValue;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Property;

/**
 * 历年分数线实体
 * 
 * 【建模说明】
 * 节点：ScoreLine
 * 关系：RECORDED_IN（分数线被哪个招生方向记录）
 *       ├── AdmissionPlan -[RECORDED_IN]-> ScoreLine
 *       └── ScoreLine -[RECORDED_IN]-> AdmissionPlan
 * 
 * 【数据结构】
 * - year: 年份（2023, 2024, 2025...）
 * - score: 录取分数线
 * - maxScore: 最高分（可选）
 * - minScore: 最低分（可选）
 * - avgScore: 平均分（可选）
 * - enrollCount: 录取人数（可选）
 * - type: 分数线类型（国家线/院校线/专业线）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Node("ScoreLine")
public class ScoreLine {

    @Id
    @GeneratedValue
    private Long id;

    /** 年份 */
    @Property("year")
    private Integer year;

    /** 录取分数线 */
    @Property("score")
    private Integer score;

    /** 最高分 */
    @Property("maxScore")
    private Integer maxScore;

    /** 最低分 */
    @Property("minScore")
    private Integer minScore;

    /** 平均分 */
    @Property("avgScore")
    private Integer avgScore;

    /** 录取人数 */
    @Property("enrollCount")
    private Integer enrollCount;

    /** 分数线类型：国家线/院校线/专业线 */
    @Property("type")
    private String type;

    /** 备注 */
    @Property("note")
    private String note;
}
