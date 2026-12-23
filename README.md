# 考研知识图谱系统（Kaoyan KG）

基于知识图谱的考研院校 / 专业信息查询与推荐系统。后端使用 Spring Boot + Neo4j + MySQL，前端使用 Vue 3 + Vite + Element Plus + ECharts。

## 功能概览

- 院校、专业、学院、考试科目、招生计划、分数线等图谱数据的查询与可视化浏览
- 院校对比、专业推荐、收藏与评分
- 用户注册 / 登录与个人中心
- 管理后台：院校管理、专业管理、用户管理、数据导入

## 项目结构

```
.
├── KaoyanKG_Backend/            # Spring Boot 后端（Java 17, Maven）
│   ├── src/main/java/           # 控制器、服务、实体、仓储
│   ├── src/main/resources/application.yml
│   └── application-local.yml.example  # 本地数据库配置模板
├── Kaoyan_Frontend/kaoyan-web/  # Vue 3 + Vite 前端
├── yzw_shuju/                   # 研招网数据整理、CSV 与 Cypher 导入脚本
├── scripts/                     # 初始化管理员、模拟数据等运维脚本
└── start-backend.bat / start-frontend.bat
```

## 环境要求

- JDK 17+、Maven 3.9+
- Node.js 18+、npm
- MySQL 8（数据库 `kaoyan_kg`）
- Neo4j 5.x（默认 `bolt://localhost:7687`）

## 本地启动

### 1. 准备数据库配置

复制配置模板并填入本机密码（该文件已被 `.gitignore` 忽略，不会提交）：

```bash
cd KaoyanKG_Backend
cp application-local.yml.example application-local.yml
```

也可以不用该文件，改为启动前设置环境变量 `NEO4J_URI`、`NEO4J_USER`、`NEO4J_PASSWORD`、`MYSQL_HOST`、`MYSQL_PORT`、`MYSQL_DATABASE`、`MYSQL_USER`、`MYSQL_PASSWORD`。

### 2. 导入图数据

按 `yzw_shuju/cypher/导入操作说明.md` 将 CSV 放入 Neo4j 的 `import` 目录并执行 `import_kaoyan.cypher`，或使用 `yzw_shuju/csv/` 下的脚本导入。

### 3. 启动后端

```bash
cd KaoyanKG_Backend
mvn spring-boot:run
```

服务地址：`http://localhost:8080`。

### 4. 启动前端

```bash
cd Kaoyan_Frontend/kaoyan-web
npm install
npm run dev
```

访问 `http://localhost:5173`。

### 5. 初始化管理员（可选）

```bash
# 先设置数据库环境变量，再执行
python scripts/create_admin.py
```

脚本会创建默认管理员 `admin`（初始密码 `admin123`），首次部署后请及时修改。

## 数据说明

`yzw_shuju/` 中的数据整理自中国研究生招生信息网公开信息，仅用于学习与研究；请遵守数据来源网站的使用条款，不要用于商业用途。

## 许可证

[MIT](./LICENSE)
