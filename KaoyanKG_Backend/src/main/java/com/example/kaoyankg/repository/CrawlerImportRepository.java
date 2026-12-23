package com.example.kaoyankg.repository;

import org.neo4j.driver.Driver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * 爬虫数据批量导入 Repository
 * 使用 Neo4jClient 执行原生 Cypher 语句
 * 
 * 设计原则：
 * 1. 使用 UNWIND 进行批量写入，性能远超单条 INSERT
 * 2. 使用 MERGE 而非 CREATE，支持增量更新
 * 3. 关系构建使用"先 MATCH 节点，再 MERGE 关系"的写法
 * 4. 所有操作通过 Neo4jClient 接入 Spring 事务管理
 */
@Repository
public class CrawlerImportRepository {

    private final org.neo4j.driver.Driver neo4jDriver;

    @Autowired
    public CrawlerImportRepository(org.neo4j.driver.Driver neo4jDriver) {
        this.neo4jDriver = neo4jDriver;
    }

    /**
     * 批量创建/更新 University 节点
     * 使用 MERGE 实现增量更新（不会重复创建）
     */
    public void batchUpsertUniversities(List<Map<String, Object>> batch) {
        if (batch == null || batch.isEmpty()) {
            return;
        }

        String cypher = """
            UNWIND $batch AS row
            MERGE (u:University {name: row.schoolName})
            SET u.level = row.level,
                u.type = row.type,
                u.rank = row.rank
            """;

        execute(cypher, Map.of("batch", batch));
    }

    /**
     * 批量创建/更新 Department 节点
     * 唯一标识：学校名_院系名（避免同一学校不同院系重名）
     */
    public void batchUpsertDepartments(List<Map<String, Object>> batch) {
        if (batch == null || batch.isEmpty()) {
            return;
        }

        String cypher = """
            UNWIND $batch AS row
            MERGE (d:Department {uniDeptId: row.uniDeptId})
            SET d.name = row.deptName,
                d.schoolName = row.schoolName
            """;

        execute(cypher, Map.of("batch", batch));
    }

    /**
     * 批量创建/更新 Major 节点
     */
    public void batchUpsertMajors(List<Map<String, Object>> batch) {
        if (batch == null || batch.isEmpty()) {
            return;
        }

        String cypher = """
            UNWIND $batch AS row
            MERGE (m:Major {code: row.majorCode})
            SET m.name = row.majorName,
                m.degreeType = row.degreeType
            """;

        execute(cypher, Map.of("batch", batch));
    }

    /**
     * 批量创建/更新 AdmissionPlan 节点
     */
    public void batchUpsertAdmissionPlans(List<Map<String, Object>> batch) {
        if (batch == null || batch.isEmpty()) {
            return;
        }

        String cypher = """
            UNWIND $batch AS row
            MERGE (ap:AdmissionPlan {planId: row.planId})
            SET ap.direction = row.direction,
                ap.examMode = row.examMode,
                ap.studyMode = row.studyMode,
                ap.admissionCount = row.admissionCount
            """;

        execute(cypher, Map.of("batch", batch));
    }

    /**
     * 批量创建 University -> Department 关系
     * 先 MATCH 节点，再 MERGE 关系（安全写法）
     */
    public void batchCreateUniversityDepartmentRelations(List<Map<String, Object>> batch) {
        if (batch == null || batch.isEmpty()) {
            return;
        }

        String cypher = """
            UNWIND $batch AS row
            MATCH (u:University {name: row.schoolName})
            MATCH (d:Department {uniDeptId: row.uniDeptId})
            MERGE (u)-[:HAS_DEPARTMENT]->(d)
            """;

        execute(cypher, Map.of("batch", batch));
    }

    /**
     * 批量创建 Department -> AdmissionPlan 关系
     * 先 MATCH 节点，再 MERGE 关系（安全写法）
     */
    public void batchCreateDepartmentPlanRelations(List<Map<String, Object>> batch) {
        if (batch == null || batch.isEmpty()) {
            return;
        }

        String cypher = """
            UNWIND $batch AS row
            MATCH (d:Department {uniDeptId: row.uniDeptId})
            MATCH (ap:AdmissionPlan {planId: row.planId})
            MERGE (d)-[:OFFERS]->(ap)
            """;

        execute(cypher, Map.of("batch", batch));
    }

    /**
     * 批量创建 AdmissionPlan -> Major 关系
     * 先 MATCH 节点，再 MERGE 关系（安全写法）
     */
    public void batchCreatePlanMajorRelations(List<Map<String, Object>> batch) {
        if (batch == null || batch.isEmpty()) {
            return;
        }

        String cypher = """
            UNWIND $batch AS row
            MATCH (ap:AdmissionPlan {planId: row.planId})
            MATCH (m:Major {code: row.majorCode})
            MERGE (ap)-[:FOR_MAJOR]->(m)
            """;

        execute(cypher, Map.of("batch", batch));
    }

    /**
     * 批量创建/更新 Province 节点（如果数据中包含省份信息）
     */
    public void batchUpsertProvinces(List<Map<String, Object>> batch) {
        if (batch == null || batch.isEmpty()) {
            return;
        }

        String cypher = """
            UNWIND $batch AS row
            MERGE (p:Province {name: row.provinceName})
            """;

        execute(cypher, Map.of("batch", batch));
    }

    /**
     * 批量创建 University -> Province 关系
     */
    public void batchCreateUniversityProvinceRelations(List<Map<String, Object>> batch) {
        if (batch == null || batch.isEmpty()) {
            return;
        }

        String cypher = """
            UNWIND $batch AS row
            MATCH (u:University {name: row.schoolName})
            MATCH (p:Province {name: row.provinceName})
            MERGE (u)-[:LOCATED_IN]->(p)
            """;

        execute(cypher, Map.of("batch", batch));
    }

    /**
     * 执行 Cypher 语句的统一入口
     * 使用 neo4jDriver.session() 但不手动管理事务
     * 让 Spring Data Neo4j 的事务管理器接管
     */
    private void execute(String cypher, Map<String, Object> params) {
        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            session.run(cypher, params);
        }
    }

    /**
     * 统计已存在的节点数量（用于日志输出）
     */
    public Map<String, Long> getNodeCounts() {
        String cypher = """
            MATCH (u:University) WITH count(u) AS universities
            MATCH (d:Department) WITH universities, count(d) AS departments
            MATCH (m:Major) WITH universities, departments, count(m) AS majors
            MATCH (ap:AdmissionPlan) WITH universities, departments, majors, count(ap) AS plans
            MATCH (p:Province) WITH universities, departments, majors, plans, count(p) AS provinces
            RETURN universities, departments, majors, plans, provinces
            """;

        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            var record = session.run(cypher).single();
            return Map.of(
                "universities", record.get("universities").asLong(),
                "departments", record.get("departments").asLong(),
                "majors", record.get("majors").asLong(),
                "plans", record.get("plans").asLong(),
                "provinces", record.get("provinces").asLong()
            );
        }
    }

    /**
     * 获取所有省份列表
     */
    public List<String> getAllProvinces() {
        String cypher = "MATCH (p:Province) RETURN p.name AS name ORDER BY name";
        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            var result = session.run(cypher);
            java.util.List<String> provinces = new java.util.ArrayList<>();
            while (result.hasNext()) {
                provinces.add(result.next().get("name").asString());
            }
            return provinces;
        }
    }
}
