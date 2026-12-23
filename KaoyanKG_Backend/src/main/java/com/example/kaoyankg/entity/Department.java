package com.example.kaoyankg.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Property;

@Node("Department")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Department {

    @Id
    private String uni_dept_id;

    @Property("name")
    private String name;
}
