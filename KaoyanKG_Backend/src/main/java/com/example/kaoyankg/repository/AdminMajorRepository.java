package com.example.kaoyankg.repository;

import com.example.kaoyankg.entity.Major;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 专业管理 Repository
 */
@Repository
public interface AdminMajorRepository extends Neo4jRepository<Major, String> {

    /**
     * 查询所有专业
     */
    @Query("MATCH (m:Major) RETURN m.code AS code, m.name AS name, m.degreeType AS degreeType")
    List<Major> findAllMajors();

    /**
     * 根据 code 查询单个专业
     */
    @Query("MATCH (m:Major {code: $code}) RETURN m.code AS code, m.name AS name, m.degreeType AS degreeType")
    Optional<Major> findByCode(@Param("code") String code);

    /**
     * 根据名称模糊搜索专业
     */
    @Query("MATCH (m:Major) WHERE m.name CONTAINS $keyword RETURN m.code AS code, m.name AS name, m.degreeType AS degreeType")
    List<Major> searchByName(@Param("keyword") String keyword);

    /**
     * 检查 code 是否已存在
     */
    @Query("MATCH (m:Major {code: $code}) RETURN count(m) AS cnt")
    int countByCode(@Param("code") String code);

    /**
     * 检查 name 是否已存在
     */
    @Query("MATCH (m:Major {name: $name}) RETURN count(m) AS cnt")
    int countByName(@Param("name") String name);

    /**
     * 删除专业
     */
    @Query("MATCH (m:Major {code: $code}) DETACH DELETE m RETURN count(m) AS deleted")
    int deleteByCode(@Param("code") String code);
}
