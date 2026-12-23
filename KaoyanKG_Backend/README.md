# 考研知识图谱后端（kaoyan-kg）

Spring Boot 3.2 + Spring Data Neo4j + Spring Data JPA + MySQL 的考研知识图谱后端服务，端口 `8080`。完整项目说明见仓库根目录 [README.md](../README.md)。

## 快速启动

```bash
# 1. 准备本地数据库配置（二选一）
cp application-local.yml.example application-local.yml   # 方式 A：编辑该文件填入密码
# 方式 B：启动前设置 NEO4J_PASSWORD / MYSQL_PASSWORD 等环境变量

# 2. 启动
mvn spring-boot:run
```

主配置在 `src/main/resources/application.yml`，敏感连接信息全部通过环境变量或本地 `application-local.yml` 注入，不提交到仓库。

## 打包

```bash
mvn clean package -DskipTests
java -jar target/kaoyan-kg-1.0.0.jar
```
