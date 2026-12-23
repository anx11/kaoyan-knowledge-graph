package com.example.kaoyankg.service;

import org.neo4j.driver.Driver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 院校-专业关系管理 Service
 */
@Service
public class UniversityMajorRelationService {

    @Autowired
    private Driver driver;

    /**
     * 查询某专业开设的学校列表
     * 返回：学校名、学院名、招生方向
     */
    public List<Map<String, Object>> findUniversitiesByMajorCode(String code) {
        String cypher = """
            MATCH (u:University)-[:HAS_DEPARTMENT]->(d:Department)-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major {code: $code})
            RETURN u.name AS universityName, d.name AS departmentName, ap.direction AS direction
            """;
        return executeQuery(cypher, Map.of("code", code));
    }

    /**
     * 从某学校删除某专业（删除 AdmissionPlan 节点）
     */
    public boolean removeMajorFromUniversity(String universityName, String departmentName, String direction, String majorCode) {
        String cypher = """
            MATCH (u:University {name: $universityName})-[:HAS_DEPARTMENT]->(d:Department {name: $departmentName})-[:OFFERS]->(ap:AdmissionPlan {direction: $direction})-[:FOR_MAJOR]->(m:Major {code: $majorCode})
            DETACH DELETE ap
            """;
        try (var session = driver.session()) {
            session.run(cypher, Map.of(
                    "universityName", universityName,
                    "departmentName", departmentName,
                    "direction", direction,
                    "majorCode", majorCode
            ));
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 查询某学校开设的所有专业
     */
    public List<Map<String, Object>> findMajorsByUniversity(String universityName) {
        String cypher = """
            MATCH (u:University {name: $universityName})-[:HAS_DEPARTMENT]->(d:Department)-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major)
            RETURN m.code AS code, m.name AS name, m.degreeType AS degreeType, d.name AS departmentName, ap.direction AS direction
            """;
        return executeQuery(cypher, Map.of("universityName", universityName));
    }

    /**
     * 执行查询并返回 List<Map>
     */
    private List<Map<String, Object>> executeQuery(String cypher, Map<String, Object> params) {
        List<Map<String, Object>> results = new ArrayList<>();
        try (var session = driver.session()) {
            var result = session.run(cypher, params);
            while (result.hasNext()) {
                var record = result.next();
                Map<String, Object> row = new HashMap<>();
                for (var key : record.keys()) {
                    Object value = record.get(key).asObject();
                    row.put(key, value);
                }
                results.add(row);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return results;
    }
}
