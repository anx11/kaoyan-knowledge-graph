package com.example.kaoyankg.repository;

import com.example.kaoyankg.entity.Major;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public interface MajorRepository extends Neo4jRepository<Major, String> {

    @Query("MATCH (d:Department {name: $collegeName})-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major) RETURN m")
    List<Major> findByDepartmentName(@Param("collegeName") String collegeName);

    @Query("MATCH (m:Major) OPTIONAL MATCH (m)<-[:FOR_MAJOR]-(:AdmissionPlan) WITH m, count(*) AS hotCount ORDER BY hotCount DESC, m.name RETURN m.name")
    List<String> findAllMajorNames();

    /**
     * 查询开设某专业的学校列表（返回学校名和学院名）
     */
    @Query("""
        MATCH (u:University)-[:HAS_DEPARTMENT]->(d:Department)-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major {code: $code})
        RETURN u.name AS universityName, d.name AS departmentName, ap.direction AS direction
        """)
    List<Map<String, Object>> findUniversitiesByMajorCode(@Param("code") String code);

    /**
     * 从某学校删除某专业（删除 University->Department->AdmissionPlan->Major 链中的 AdmissionPlan 节点及关系）
     * 删除条件：学校名 + 学院名 + 招生方向
     */
    @Query("""
        MATCH (u:University {name: $universityName})-[:HAS_DEPARTMENT]->(d:Department {name: $departmentName})-[:OFFERS]->(ap:AdmissionPlan {direction: $direction})-[:FOR_MAJOR]->(m:Major {code: $code})
        DETACH DELETE ap
        RETURN count(ap) AS deleted
        """)
    int removeMajorFromUniversity(
            @Param("universityName") String universityName,
            @Param("departmentName") String departmentName,
            @Param("direction") String direction,
            @Param("code") String code);
}
