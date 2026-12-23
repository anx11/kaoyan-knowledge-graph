# 考研知识图谱系统（Kaoyan KG）

基于知识图谱的考研院校 / 专业信息查询与推荐系统。**学校、院系、专业、招生计划、考试科目、分数线及关系全部存储在 Neo4j**；MySQL 只存储用户账户（`users` 表），Neo4j 中的 `User` 节点仅作为收藏/评分关系的影子节点。

- 后端：Spring Boot 3.2 + Spring Data Neo4j + Spring Data JPA + MySQL + Neo4j 5
- 前端：Vue 3 + Vite + Element Plus + ECharts

## 项目结构

```
.
├── KaoyanKG_Backend/            # Spring Boot 后端（Java 17, Maven）
│   ├── src/main/java/com/example/kaoyankg/
│   │   ├── config/Neo4jSchemaConfig.java   # 启动时幂等创建唯一约束/索引
│   │   ├── entity/              # Neo4j 节点实体（University/Department/Major/...）
│   │   ├── entity/sql/          # MySQL 实体（仅 SqlUser）
│   │   ├── repository/          # Neo4j 仓库与查询
│   │   ├── service/  controller/  dto/
│   ├── src/main/resources/application.yml
│   └── application-local.yml.example       # 本地数据库配置模板
├── Kaoyan_Frontend/kaoyan-web/  # Vue 3 + Vite 前端；src/api/http.js 统一 API 基址
├── yzw_shuju/
│   ├── cypher/computer_majors_refined.csv  # 研招网原始宽表（数据准备输入）
│   ├── csv/generate_csv.py                 # 宽表 → 拆分节点/关系 CSV
│   ├── csv/nodes_*.csv, edges_*.csv        # Neo4j LOAD CSV 数据文件
│   └── csv/import_cypher.cql               # 唯一标准导入脚本
├── scripts/
│   ├── import_yzw_data.py       # 统一导入 + 校验（CSV → Neo4j）
│   ├── create_admin.py          # 初始化默认管理员（MySQL + Neo4j 影子节点）
│   ├── update_role.py
│   ├── generate_score_data.py   # 演示数据：随机分数线（需 --with-demo-scores）
│   └── generate_favorites.py    # 演示数据：随机收藏（需 --with-demo-favorites）
└── start-backend.bat / start-frontend.bat / yzw_shuju/start_mysql.bat
```

## 数据模型（Neo4j）

节点与业务唯一键：

| 标签 | 唯一键 | 说明 |
|---|---|---|
| `Province` | `name` | 省份 |
| `University` | `name` | 院校；`code`、`level`、`type`、`rank`、`description` 为可选属性 |
| `Department` | `uni_dept_id` | 院系，值为 `学校名_院系名` |
| `Major` | `code` | 专业（国家统一专业代码） |
| `ExamSubject` | `name` | 考试科目 |
| `AdmissionPlan` | `id`（字符串） | 招生计划；`score2023/2024/2025` 为可选历年分数线 |
| `User` | `userId` | 影子节点，`userId` 对应 MySQL `users.id` |

关系：`LOCATED_IN`（University→Province）、`HAS_DEPARTMENT`（University→Department）、`OFFERS`（Department→AdmissionPlan）、`FOR_MAJOR`（AdmissionPlan→Major）、`SUBJECT_1~4`（AdmissionPlan→ExamSubject）、`FAVORITES`（User→AdmissionPlan）、`RATED`（User→University）。

> 分数数据当前不存在于原始 CSV，默认导入后分数线为空；演示环境可显式生成随机分数（见下）。

## 环境要求

- JDK 17+、Maven 3.9+
- Node.js 18+、npm
- MySQL 8（数据库 `kaoyan_kg`，仅 `users` 表，JPA `ddl-auto: update` 自动建表）
- Neo4j 5.x（默认 `bolt://localhost:7687`，需要可以得到其 `import` 目录路径）
- Python 3.10+（导入与演示脚本，需要 `neo4j`、`pymysql` 依赖：`pip install neo4j pymysql`）

## 本地启动

### 1. 准备数据库配置

复制 `KaoyanKG_Backend/application-local.yml.example` 为 `application-local.yml` 并填入本机 MySQL / Neo4j 密码（该文件已被 `.gitignore` 忽略）。也可以不用该文件，改为启动前设置环境变量：

`NEO4J_URI`（默认 `bolt://localhost:7687`）、`NEO4J_USER`、`NEO4J_PASSWORD`、`MYSQL_HOST`、`MYSQL_PORT`、`MYSQL_DATABASE`、`MYSQL_USER`、`MYSQL_PASSWORD`

```bash
cd KaoyanKG_Backend
cp application-local.yml.example application-local.yml
```

### 2. 准备并导入图数据（纯 Neo4j）

数据链路：`yzw_shuju/cypher/computer_majors_refined.csv` → `yzw_shuju/csv/generate_csv.py` → `yzw_shuju/csv/nodes_*.csv / edges_*.csv` → `scripts/import_yzw_data.py` → Neo4j。

```bash
# 可选：从原始宽表重新生成拆分 CSV（仓库已包含生成结果）
python yzw_shuju/csv/generate_csv.py

# 设置 Neo4j 连接信息后导入；--import-dir 填 Neo4j 的 import 目录
export NEO4J_URI=bolt://localhost:7687
export NEO4J_USER=neo4j
export NEO4J_PASSWORD=你的密码
python scripts/import_yzw_data.py --import-dir "C:/path/to/neo4j/import"
```

脚本会：去除 CSV 的 UTF-8 BOM 并复制到 import 目录 → 创建唯一约束 → 执行 `import_cypher.cql` → 校验节点/关系数量、重复键和孤立节点。重复执行是幂等的。

仅校验已有数据：

```bash
python scripts/import_yzw_data.py --check-only
```

演示环境可选：显式生成随机分数线（默认正式导入不会生成）：

```bash
python scripts/import_yzw_data.py --import-dir "C:/path/to/neo4j/import" --with-demo-scores
# 或单独执行
python scripts/generate_score_data.py --with-demo-scores

# 生成随机收藏（User-[:FAVORITES]->AdmissionPlan）
python scripts/generate_favorites.py --with-demo-favorites
```

### 3. 启动后端

```bash
cd KaoyanKG_Backend
mvn spring-boot:run
```

后端地址 `http://localhost:8080`。启动时会幂等创建 Neo4j 唯一约束/索引（见 `Neo4jSchemaConfig`）。如果已有旧数据存在重复节点导致约束创建失败，先清理重复节点。

### 4. 启动前端

```bash
cd Kaoyan_Frontend/kaoyan-web
npm install
npm run dev
```

访问 `http://localhost:5173`。API 基址通过 `VITE_API_BASE_URL` 配置，默认 `/api`；开发代理目标通过 `VITE_DEV_PROXY_TARGET` 配置，默认 `http://localhost:8080`（参考 `.env.example`）。生产构建 `npm run build` 后用任意静态服务器托管 `dist/`，并将 `/api` 反向代理到后端即可。

### 5. 初始化管理员（可选）

```bash
# 先设置 MYSQL_* / NEO4J_* 环境变量
python scripts/create_admin.py
```

脚本会创建默认管理员 `admin`（初始密码 `admin123`），同时在 Neo4j 建 `:User` 影子节点；首次部署后请修改密码。

## 数据说明

`yzw_shuju/cypher/computer_majors_refined.csv` 整理自中国研究生招生信息网公开信息，仅用于学习与研究；请遵守数据来源网站的使用条款，不要用于商业用途。

## 许可证

[MIT](./LICENSE)
