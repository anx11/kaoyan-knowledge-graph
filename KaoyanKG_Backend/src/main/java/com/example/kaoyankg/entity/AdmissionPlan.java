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

    @Id
    private Long id;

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
}
