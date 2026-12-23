package com.example.kaoyankg.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Property;
import org.springframework.data.neo4j.core.schema.Relationship;

import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Node("University")
public class University {

    /**
     * 院校名称作为业务唯一键（当前数据集不含学校代码）
     */
    @Id
    private String name;

    @Property("code")
    private String code;

    @Property("level")
    private String level;

    @Property("rank")
    private Integer rank;

    @Property("type")
    private String type;

    @Property("description")
    private String description;

    @Relationship(type = "LOCATED_IN")
    private Province province;

    @Relationship(type = "HAS_DEPARTMENT")
    private Set<Department> departments;
}
