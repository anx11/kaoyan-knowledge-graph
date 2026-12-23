# 考研知识图谱后端（kaoyan-kg）

Spring Boot 3.2 + Spring Data Neo4j + Spring Data JPA + MySQL 的考研知识图谱后端服务，端口 `8080`。完整项目说明见仓库根目录 [README.md](../README.md)。

## 存储职责

- **Neo4j**：全部学校数据（`Province`、`University`、`Department`、`Major`、`ExamSubject`、`AdmissionPlan` 及关系）、用户影子节点 `User`、收藏 `FAVORITES`、评分 `RATED`。
- **MySQL**：只存储 `users` 用户账户表（`entity/sql/SqlUser.java`）；`ddl-auto: update` 自动建表。

## 快速启动

```bash
# 1. 准备本地数据库配置（二选一）
cp application-local.yml.example application-local.yml   # 方式 A：编辑该文件填入密码
# 方式 B：启动前设置 NEO4J_PASSWORD / MYSQL_PASSWORD 等环境变量

# 2. 导入图数据（见根 README 或 yzw_shuju/cypher/导入操作说明.md）
python ../scripts/import_yzw_data.py --import-dir "C:/path/to/neo4j/import"

# 3. 启动
mvn spring-boot:run
```

主配置在 `src/main/resources/application.yml`。启动时 `config/Neo4jSchemaConfig.java` 幂等创建唯一约束/索引。

## 打包

```bash
mvn clean package -DskipTests
java -jar target/kaoyan-kg-1.0.0.jar
```
