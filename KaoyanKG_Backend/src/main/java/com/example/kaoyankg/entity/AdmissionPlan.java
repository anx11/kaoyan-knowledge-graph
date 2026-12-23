package com.example.kaoyankg.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Property;

@Node("AdmissionPlan")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdmissionPlan {

    /**
     * 招生计划业务 ID（研招网原始计划 id，统一按字符串处理）
     */
    @Id
    private String id;

    @Property("direction")
    private String direction;

    @Property("studyMode")
    private String studyMode;

    @Property("examMode")
    private String examMode;

    @Property("admissionCount")
    private Integer admissionCount;

    @Property("tutor")
    private String tutor;

    @Property("soldierPlan")
    private String soldierPlan;

    @Property("minorityPlan")
    private String minorityPlan;

    @Property("score2023")
    private Integer score2023;

    @Property("score2024")
    private Integer score2024;

    @Property("score2025")
    private Integer score2025;
}
