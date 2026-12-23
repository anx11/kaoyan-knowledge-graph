package com.example.kaoyankg.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Property;

@Node("Major")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Major {

    @Id
    private String code;

    @Property("name")
    private String name;

    @Property("degreeType")
    private String degreeType;
}
