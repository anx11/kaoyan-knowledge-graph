package com.example.kaoyankg.controller;

import com.example.kaoyankg.entity.University;
import com.example.kaoyankg.entity.sql.SqlUser;
import com.example.kaoyankg.repository.SchoolRepository;
import com.example.kaoyankg.repository.sql.SqlUserRepository;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/test")
public class TestController {

    @Autowired
    private SchoolRepository schoolRepository;

    @Autowired
    private SqlUserRepository sqlUserRepository;

    @Autowired
    private Driver neo4jDriver;

    /**
     * 测试接口：查询前 10 条学校数据
     * 调用 Repository 的原生 Cypher 查询方法
     */
    @GetMapping("/schools")
    public ResponseEntity<Map<String, Object>> getSchools() {
        Map<String, Object> response = new HashMap<>();

        try {
            // 调用原生 Cypher 查询方法
            List<University> schools = schoolRepository.findAll();

            response.put("success", true);
            response.put("message", "成功连接到 Neo4j 数据库并查询到数据");
            response.put("data", schools);
            response.put("count", schools.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "数据库查询失败：" + e.getMessage());
            response.put("data", null);
            response.put("count", 0);

            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 测试接口：获取学校总数
     */
    @GetMapping("/schools/count")
    public ResponseEntity<Map<String, Object>> getSchoolCount() {
        Map<String, Object> response = new HashMap<>();

        try {
            // 调用原生 Cypher 统计方法
            long count = schoolRepository.count();

            response.put("success", true);
            response.put("message", "成功获取学校总数");
            response.put("count", count);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "获取学校总数失败：" + e.getMessage());
            response.put("count", 0);

            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 测试接口：根据名称搜索学校
     */
    @GetMapping("/schools/search")
    public ResponseEntity<Map<String, Object>> searchSchools(
            @RequestParam(value = "name", required = false) String name) {
        Map<String, Object> response = new HashMap<>();

        try {
            List<University> schools;

            if (name != null && !name.isEmpty()) {
                // 调用原生 Cypher 模糊搜索
                schools = schoolRepository.findByNameContaining(name);
                response.put("message", "根据名称 '" + name + "' 搜索到 " + schools.size() + " 条结果");
            } else {
                // 无关键词时返回前 10 条
                schools = schoolRepository.findAll();
                response.put("message", "未提供搜索关键词，返回前 10 条数据");
            }

            response.put("success", true);
            response.put("data", schools);
            response.put("count", schools.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "搜索失败：" + e.getMessage());
            response.put("data", null);
            response.put("count", 0);

            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 调试接口：直接用原生 Bolt 查询学校总数（绕过 SDN 实体映射）
     */
    @GetMapping("/schools/count-native")
    public ResponseEntity<Map<String, Object>> getSchoolCountNative() {
        Map<String, Object> response = new HashMap<>();
        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            Record record = session.run("MATCH (u:University) RETURN count(u) AS cnt").single();
            long count = record.get("cnt").asLong();
            response.put("success", true);
            response.put("message", "原生 Bolt 查询成功");
            response.put("count", count);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "原生查询失败：" + e.getMessage());
            response.put("count", 0);
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 调试接口：直接用原生 Bolt 查询学校列表（绕过 SDN 实体映射）
     */
    @GetMapping("/schools/list-native")
    public ResponseEntity<Map<String, Object>> getSchoolsNative() {
        Map<String, Object> response = new HashMap<>();
        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            List<Record> records = session.run("MATCH (u:University) RETURN u.name AS name, coalesce(u.code, '') AS code LIMIT 10").list();
            List<Map<String, Object>> data = new ArrayList<>();
            for (Record r : records) {
                Map<String, Object> row = new HashMap<>();
                row.put("name", r.get("name").asString("未命名"));
                row.put("code", r.get("code").asString("无代码"));
                data.add(row);
            }
            response.put("success", true);
            response.put("message", "原生 Bolt 查询成功");
            response.put("data", data);
            response.put("count", data.size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "原生查询失败：" + e.getMessage());
            response.put("data", null);
            response.put("count", 0);
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 调试接口：查询数据库中所有标签及节点数量
     */
    @GetMapping("/db/labels")
    public ResponseEntity<Map<String, Object>> getDbLabels() {
        Map<String, Object> response = new HashMap<>();
        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            List<Record> records = session.run(
                "CALL db.labels() YIELD label RETURN label ORDER BY label").list();
            List<String> labels = new ArrayList<>();
            for (Record r : records) {
                labels.add(r.get("label").asString());
            }
            response.put("success", true);
            response.put("labels", labels);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "查询标签失败：" + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 调试接口：查看 MySQL users 表中的所有用户
     */
    @GetMapping("/debug/mysql-users")
    public ResponseEntity<Map<String, Object>> debugMysqlUsers() {
        Map<String, Object> response = new HashMap<>();
        try {
            List<SqlUser> users = sqlUserRepository.findAll();
            List<Map<String, Object>> userData = new ArrayList<>();
            for (SqlUser user : users) {
                Map<String, Object> row = new HashMap<>();
                row.put("id", user.getId());
                row.put("username", user.getUsername());
                row.put("nickname", user.getNickname());
                row.put("role", user.getRole());
                row.put("score", user.getScore());
                row.put("province", user.getProvince());
                // 不返回密码
                userData.add(row);
            }
            response.put("success", true);
            response.put("message", "查询 MySQL users 表成功");
            response.put("count", userData.size());
            response.put("data", userData);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "查询失败：" + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 健康检查接口
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "考研知识图谱后端服务运行正常");
        response.put("service", "kaoyan-kg");
        response.put("timestamp", System.currentTimeMillis());

        return ResponseEntity.ok(response);
    }

    /**
     * 调试接口：查看 AdmissionPlan 节点的所有属性和示例值
     */
    @GetMapping("/debug/admission-plan-schema")
    public ResponseEntity<Map<String, Object>> debugAdmissionPlanSchema() {
        Map<String, Object> response = new HashMap<>();
        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            // 1. 看 5 条原始节点数据
            List<Record> samples = session.run(
                "MATCH (ap:AdmissionPlan) RETURN ap LIMIT 3").list();

            // 2. 统计各属性非空数量
            List<Record> counts = session.run(
                "MATCH (ap:AdmissionPlan) " +
                "RETURN ap.score2024 AS score2024, ap.direction AS direction, " +
                "       ap.studyMode AS studyMode, ap.admissionCount AS admissionCount " +
                "LIMIT 1").list();

            // 3. 统计 score2024 非空的记录数
            Record scoreLineCount = session.run(
                "MATCH (ap:AdmissionPlan) WHERE ap.score2024 IS NOT NULL RETURN count(ap) AS cnt").single();

            Record totalCount = session.run(
                "MATCH (ap:AdmissionPlan) RETURN count(ap) AS cnt").single();

            Map<String, Object> data = new HashMap<>();
            data.put("totalCount", totalCount.get("cnt").asLong());
            data.put("scoreLineNotNullCount", scoreLineCount.get("cnt").asLong());
            data.put("sampleRecords", samples.stream().map(r -> r.get("ap").asMap()).toList());

            response.put("success", true);
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 调试接口：查看 Neo4j 中的省份数据
     */
    @GetMapping("/debug/neo4j-provinces")
    public ResponseEntity<Map<String, Object>> debugNeo4jProvinces() {
        Map<String, Object> response = new HashMap<>();
        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            List<Record> records = session.run("MATCH (p:Province) RETURN p.name AS name ORDER BY name").list();
            List<String> provinces = new ArrayList<>();
            for (Record r : records) {
                provinces.add(r.get("name").asString());
            }
            response.put("success", true);
            response.put("message", "查询 Neo4j Province 节点成功");
            response.put("count", provinces.size());
            response.put("data", provinces);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "查询失败：" + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
}
