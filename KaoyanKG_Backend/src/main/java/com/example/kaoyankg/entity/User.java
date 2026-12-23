package com.example.kaoyankg.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Property;

/**
 * 用户实体类 - Neo4j 图数据库中的影子节点
 *
 * 注意：本类仅作为关系锚点使用，不存储用户账户信息。
 * 用户账户信息存储在 MySQL 的 users 表中。
 *
 * 作用：用于图谱查询中的收藏关系等图遍历操作。
 */
@Node("User")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {

    /**
     * 用户ID（对应 MySQL users 表的主键）
     * 作为 Neo4j 图谱中的关系锚点
     */
    @Id
    @Property("userId")
    private Long userId;
}
