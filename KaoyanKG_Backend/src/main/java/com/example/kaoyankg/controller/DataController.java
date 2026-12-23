package com.example.kaoyankg.controller;

import com.example.kaoyankg.entity.Department;
import com.example.kaoyankg.entity.Major;
import com.example.kaoyankg.entity.University;
import com.example.kaoyankg.entity.User;
import com.example.kaoyankg.entity.sql.SqlUser;
import com.example.kaoyankg.repository.CollegeRepository;
import com.example.kaoyankg.repository.MajorRepository;
import com.example.kaoyankg.repository.SchoolRepository;
import com.example.kaoyankg.repository.UserRepository;
import com.example.kaoyankg.repository.sql.SqlUserRepository;
import org.neo4j.driver.Driver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api")
public class DataController {

    @Autowired
    private SchoolRepository schoolRepository;

    @Autowired
    private CollegeRepository collegeRepository;

    @Autowired
    private MajorRepository majorRepository;

    @Autowired
    private Driver neo4jDriver;

    @Autowired
    private SqlUserRepository sqlUserRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @GetMapping("/schools")
    public ResponseEntity<Map<String, Object>> getAllSchools() {
        Map<String, Object> response = new HashMap<>();
        try {
            List<University> schools = schoolRepository.findAll();
            response.put("success", true);
            response.put("data", schools);
            response.put("count", schools.size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "查询学校列表失败：" + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/colleges")
    public ResponseEntity<Map<String, Object>> getCollegesBySchool(
            @RequestParam("schoolName") String schoolName) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<Department> colleges = collegeRepository.findByProvinceName(schoolName);
            response.put("success", true);
            response.put("data", colleges);
            response.put("count", colleges.size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "查询学院列表失败：" + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/majors")
    public ResponseEntity<Map<String, Object>> getMajorsByCollege(
            @RequestParam("collegeName") String collegeName) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<Major> majors = majorRepository.findByDepartmentName(collegeName);
            response.put("success", true);
            response.put("data", majors);
            response.put("count", majors.size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "查询专业列表失败：" + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/major-list")
    public ResponseEntity<Map<String, Object>> getAllMajorNames() {
        Map<String, Object> response = new HashMap<>();
        try {
            List<String> majorNames = majorRepository.findAllMajorNames();
            response.put("success", true);
            response.put("data", majorNames);
            response.put("count", majorNames.size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "查询专业列表失败：" + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/init-test-data")
    public ResponseEntity<Map<String, Object>> initTestData() {
        Map<String, Object> response = new HashMap<>();
        try {
            // 1. 创建 MySQL 管理员用户
            if (!sqlUserRepository.existsByUsername("test_admin")) {
                SqlUser admin = new SqlUser();
                admin.setUsername("test_admin");
                admin.setPassword(passwordEncoder.encode("123456"));
                admin.setNickname("测试管理员");
                admin.setRole("admin");
                SqlUser savedAdmin = sqlUserRepository.save(admin);

                // 2. 在 Neo4j 中创建影子节点
                User shadowUser = new User();
                shadowUser.setUserId(savedAdmin.getId());
                userRepository.save(shadowUser);
            }

            // 3. 创建收藏关系
            try (org.neo4j.driver.Session session = neo4jDriver.session()) {
                // 获取 test_admin 的 userId
                SqlUser admin = sqlUserRepository.findByUsername("test_admin").orElse(null);
                if (admin != null) {
                    Long userId = admin.getId();

                    // 创建收藏关系（收藏前10个招生计划，统一为 User-[:FAVORITES]->AdmissionPlan）
                    session.run("""
                        MATCH (usr:User {userId: $userId})
                        MATCH (ap:AdmissionPlan)
                        WITH usr, ap ORDER BY ap.id LIMIT 10
                        MERGE (usr)-[f:FAVORITES]->(ap)
                        ON CREATE SET f.createdAt = datetime()
                        """, org.neo4j.driver.Values.parameters("userId", userId));

                    // 创建评分关系（评分前5所院校）
                    session.run("""
                        MATCH (usr:User {userId: $userId})
                        MATCH (u:University)
                        WITH usr, u ORDER BY u.name LIMIT 5
                        MERGE (usr)-[:RATED {score: toInteger(rand() * 3 + 3), comment: '测试评分', createTime: datetime()}]->(u)
                        """, org.neo4j.driver.Values.parameters("userId", userId));
                }
            }

            // 4. 统计结果
            try (org.neo4j.driver.Session session = neo4jDriver.session()) {
                long favoritesCreated = session.run("MATCH ()-[r:FAVORITES]->() RETURN count(r) AS count").single().get("count").asLong();
                long ratingsCreated = session.run("MATCH ()-[r:RATED]->() RETURN count(r) AS count").single().get("count").asLong();

                response.put("success", true);
                response.put("message", "测试数据初始化成功");
                response.put("data", Map.of(
                        "favoritesCreated", favoritesCreated,
                        "ratingsCreated", ratingsCreated
                ));
            }

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "初始化失败：" + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
}
