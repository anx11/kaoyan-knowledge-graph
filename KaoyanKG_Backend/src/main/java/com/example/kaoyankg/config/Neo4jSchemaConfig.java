package com.example.kaoyankg.config;

import org.neo4j.driver.Driver;
import org.neo4j.driver.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Neo4j 图数据模式初始化配置
 * 启动时幂等创建唯一约束/索引，保证核心业务主键不重复
 */
@Configuration
public class Neo4jSchemaConfig {

    private static final Logger log = LoggerFactory.getLogger(Neo4jSchemaConfig.class);

    private static final List<String> CONSTRAINTS = List.of(
            "CREATE CONSTRAINT province_name_unique IF NOT EXISTS FOR (n:Province) REQUIRE n.name IS UNIQUE",
            "CREATE CONSTRAINT university_name_unique IF NOT EXISTS FOR (n:University) REQUIRE n.name IS UNIQUE",
            "CREATE CONSTRAINT department_uni_dept_id_unique IF NOT EXISTS FOR (n:Department) REQUIRE n.uni_dept_id IS UNIQUE",
            "CREATE CONSTRAINT major_code_unique IF NOT EXISTS FOR (n:Major) REQUIRE n.code IS UNIQUE",
            "CREATE CONSTRAINT exam_subject_name_unique IF NOT EXISTS FOR (n:ExamSubject) REQUIRE n.name IS UNIQUE",
            "CREATE CONSTRAINT admission_plan_id_unique IF NOT EXISTS FOR (n:AdmissionPlan) REQUIRE n.id IS UNIQUE",
            "CREATE CONSTRAINT user_user_id_unique IF NOT EXISTS FOR (n:User) REQUIRE n.userId IS UNIQUE"
    );

    @Bean
    public ApplicationRunner neo4jSchemaInitializer(Driver neo4jDriver) {
        return args -> {
            try (Session session = neo4jDriver.session()) {
                for (String statement : CONSTRAINTS) {
                    session.run(statement).consume();
                }
                log.info("Neo4j 唯一约束/索引检查完成，共 {} 项", CONSTRAINTS.size());
            } catch (Exception e) {
                log.error("Neo4j 唯一约束/索引初始化失败，请先清理重复节点后重试: {}", e.getMessage());
                throw new IllegalStateException("Neo4j schema initialization failed", e);
            }
        };
    }
}
