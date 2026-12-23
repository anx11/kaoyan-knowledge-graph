package com.example.kaoyankg.repository;

import com.example.kaoyankg.entity.University;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 管理员院校管理 Repository
 * 使用原生 Cypher 查询，避免 SDN 级联加载关系（departments/province）
 * 直接返回 University 节点属性，保证性能和序列化安全
 * 注意：Neo4j 节点 ID（_id）即为学校名称 name
 */
@Repository
public interface AdminUniversityRepository extends Neo4jRepository<University, String> {

    /**
     * 查询所有院校节点（仅节点属性，不含关系）
     */
    @Query("MATCH (u:University) RETURN coalesce(u.code, '') AS code, u.name AS name, coalesce(u.level, '') AS level, u.rank AS rank, coalesce(u.type, '') AS type, coalesce(u.description, '') AS description")
    List<University> findAllNodes();

    /**
     * 根据 name 查询单个院校节点
     */
    @Query("MATCH (u:University {name: $name}) RETURN coalesce(u.code, '') AS code, u.name AS name, coalesce(u.level, '') AS level, u.rank AS rank, coalesce(u.type, '') AS type, coalesce(u.description, '') AS description")
    Optional<University> findByName(@Param("name") String name);

    /**
     * 检查 name 是否已存在
     */
    @Query("MATCH (u:University {name: $name}) RETURN count(u) AS cnt")
    int countByName(@Param("name") String name);

    /**
     * 根据名称模糊搜索院校
     */
    @Query("MATCH (u:University) WHERE u.name CONTAINS $keyword RETURN coalesce(u.code, '') AS code, u.name AS name, coalesce(u.level, '') AS level, u.rank AS rank, coalesce(u.type, '') AS type, coalesce(u.description, '') AS description")
    List<University> searchByName(@Param("keyword") String keyword);
}
