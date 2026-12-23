# 考研知识图谱系统（Kaoyan KG）

基于知识图谱的考研院校 / 专业信息查询与推荐系统。**学校、院系、专业、招生计划、考试科目、分数线及关系全部存储在 Neo4j**；MySQL 只存储用户账户（`users` 表），Neo4j 中的 `User` 节点仅作为收藏/评分关系的影子节点。

- 后端：Spring Boot 3.2 + Spring Data Neo4j + Spring Data JPA + MySQL + Neo4j 5
- 前端：Vue 3 + Vite + Element Plus + ECharts
- 默认端口：后端 `8080`，前端开发 `5173`，MySQL `3306`，Neo4j Bolt `7687`

## 5 分钟启动清单（不含首次依赖下载）

按顺序执行即可跑通最简流程，详细说明见后文。

1. **准备环境**：JDK 17+、Maven 3.9+、Node.js 18+、Python 3.10+、MySQL 8、Neo4j 5.x，并启动 MySQL 与 Neo4j。
2. **安装 Python 依赖**：
   ```bash
   pip install neo4j pymysql
   ```
3. **创建 MySQL 数据库**（JPA 会建 `users` 表，但不会建库）：
   ```bash
   mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS kaoyan_kg DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
   ```
4. **填入本地数据库密码**：
   ```bash
   cd KaoyanKG_Backend
   cp application-local.yml.example application-local.yml
   # 编辑 application-local.yml，填写 NEO4J_PASSWORD / MYSQL_PASSWORD 等
   ```
5. **导入 Neo4j 图数据**（回到仓库根目录执行）：
   ```bash
   python scripts/import_yzw_data.py --import-dir "C:/path/to/neo4j/import"
   ```
6. **启动后端**：
   ```bash
   cd KaoyanKG_Backend
   mvn spring-boot:run
   # 另开终端验证：curl http://localhost:8080/api/test/health
   ```
7. **启动前端**：
   ```bash
   cd Kaoyan_Frontend/kaoyan-web
   npm install
   npm run dev
   ```
   浏览器打开 `http://localhost:5173`。
8. **（可选）初始化管理员**：`python scripts/create_admin.py`，创建默认管理员 `admin` / `admin123`，首次使用后请修改密码。

**启动成功判断**：
- `curl http://localhost:8080/api/test/health` 返回 `success: true`；
- `curl http://localhost:8080/api/test/schools/count` 返回的学校数量与导入数据一致（当前 CSV 约 495 所）；
- 前端 `http://localhost:5173` 能打开且首页/图谱页有数据。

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
│   ├── cypher/computer_majors_refined.csv  # 研招网原始宽表（数据准备输入，勿手改）
│   ├── csv/generate_csv.py                 # 宽表 → 拆分节点/关系 CSV
│   ├── csv/nodes_*.csv, edges_*.csv        # 由 generate_csv.py 生成的导入数据（勿手改）
│   └── csv/import_cypher.cql               # 唯一标准导入脚本
├── scripts/
│   ├── import_yzw_data.py       # 统一导入 + 校验（CSV → Neo4j）
│   ├── create_admin.py          # 初始化默认管理员（MySQL + Neo4j 影子节点）
│   ├── update_role.py           # 将 admin2 更新为管理员（演示/运维脚本）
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

## 环境变量与配置

首个能提供配置的位置生效：`application-local.yml`（工作目录下，已被忽略）或环境变量。

| 变量 | 作用 | 默认值 |
|---|---|---|
| `NEO4J_URI` | Neo4j Bolt 地址 | `bolt://localhost:7687` |
| `NEO4J_USER` | Neo4j 用户名 | `neo4j` |
| `NEO4J_PASSWORD` | Neo4j 密码 | 无（必须设置） |
| `MYSQL_HOST` / `MYSQL_PORT` | MySQL 地址/端口 | `localhost` / `3306` |
| `MYSQL_DATABASE` | MySQL 数据库名 | `kaoyan_kg` |
| `MYSQL_USER` / `MYSQL_PASSWORD` | MySQL 账号密码 | `root` / 无（必须设置） |
| `NEO4J_IMPORT_DIR` | 等价于 `import_yzw_data.py --import-dir` | 无 |
| `VITE_API_BASE_URL` | 前端 API 基址（构建/运行时） | `/api` |
| `VITE_DEV_PROXY_TARGET` | Vite 开发代理目标 | `http://localhost:8080` |
| `MYSQL_HOME` / `MYSQL_INI` / `MYSQL_DATA` | `yzw_shuju/start_mysql.bat` 使用的 MySQL 路径 | `C:\Program Files\MySQL\MySQL Server 8.0` 等 |
| `API_BASE_URL` | `KaoyanKG_Backend/create-test-data.ps1` 使用的后端地址 | `http://localhost:8080` |

Python 脚本依赖：`import_yzw_data.py` 需要 `neo4j`；`create_admin.py` / `update_role.py` / 演示脚本需要 `neo4j` 与 `pymysql`。

## API 速查

数据来源说明：除 `/api/user/*`、`/api/admin/*` 的用户部分走 MySQL 外，其余学校/图谱/收藏/评分数据均走 Neo4j。管理端接口需请求头 `x-username`（值为 MySQL 中角色为 `admin` 的用户名）；其余接口当前无统一登录拦截。

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/test/health` | 健康检查 |
| GET | `/api/test/schools` / `/api/test/schools/count` | 调试：学校列表（前 10 条）/ 学校总数 |
| GET | `/api/stats` | 首页统计：学校/专业/招生计划/收藏/评分/用户数及排行 |
| GET | `/api/stats/simple` | 精简统计指标 |
| GET | `/api/major-list` | 全部专业名称列表 |
| GET | `/api/user/provinces` | 省份列表（从 Neo4j Province 读取） |
| POST | `/api/user/register` / `/api/user/login` | 注册 / 登录（MySQL `users`，BCrypt） |
| POST | `/api/user/update` | 修改个人资料/意向（MySQL） |
| GET | `/api/graph/school?schoolName=` | 某校图谱节点与关系 |
| GET | `/api/graph/school/detail?schoolName=` | 学校简介、招生计划、历年分数 |
| GET | `/api/graph/search?keyword=` | 按专业/方向关键词检索图谱 |
| GET | `/api/graph/hot-majors` | 热门专业 TOP10 |
| GET | `/api/graph/score-trend?schoolName=&majorName=` | 某校/某专业历年分数趋势（无数据返回空数组） |
| GET | `/api/recommend?targetMajor=&targetProvince=&targetLevel=&userScore=&userId=` | 智能推荐（推荐服务以 `score2024` 评估） |
| POST | `/api/favorite/toggle?userId=&planKey=` | 切换收藏（`User-[:FAVORITES]->AdmissionPlan`） |
| GET | `/api/favorite/list?userId=` | 我的收藏 |
| POST | `/api/rating/add` / `/api/rating/update` / `/api/rating/delete` | 评分增改删（`User-[:RATED]->University`） |
| GET | `/api/rating/list?userId=` / `/api/rating/detail?userId=&schoolCode=` | 我的评分 / 单校评分 |
| POST | `/api/compare/schools` | 多院校对比 |
| GET | `/api/export/csv/all` / `/api/export/csv/school` | 导出 Neo4j 数据为 CSV |
| GET/POST/PUT/DELETE | `/api/admin/universities`、`/api/admin/majors`、`/api/admin/users`、`/api/admin/stats`、`/api/admin/import` | 管理后台（需 `x-username`）；`/import` 为 multipart CSV 上传导入 |
| POST/GET | `/api/recommendation/profile` / `/api/recommendation/universities` / `/api/recommendation/profile/{userId}` | 基于用户画像的推荐（`RecommendationService`） |

**收藏 `planKey` 格式**：`学校名称:::院系名称:::专业名称:::研究方向`（方向可为空串，例如 `上海交通大学:::电子信息与电气工程学院:::计算机科学与技术:::不区分研究方向`）。`/api/favorite/toggle` 依赖该格式定位 `AdmissionPlan`。

**主要返回结构**：多数接口返回 `{ "success": true/false, "message": "...", "data": ... }`；`/api/stats`、`/api/recommendation/*` 等使用统一 `Result{code,message,data}`（`code=200` 成功）。具体字段以对应 Controller / DTO 为准。

## 本地启动（详细）

### 1. 准备数据库配置

复制 `KaoyanKG_Backend/application-local.yml.example` 为 `application-local.yml` 并填入本机 MySQL / Neo4j 密码（该文件已被 `.gitignore` 忽略）。也可以不用该文件，改为启动前设置环境变量：

`NEO4J_URI`、`NEO4J_USER`、`NEO4J_PASSWORD`、`MYSQL_HOST`、`MYSQL_PORT`、`MYSQL_DATABASE`、`MYSQL_USER`、`MYSQL_PASSWORD`。

```bash
cd KaoyanKG_Backend
cp application-local.yml.example application-local.yml
```

> Windows PowerShell 设置环境变量使用 `$env:NEO4J_PASSWORD="..."`；cmd 使用 `set NEO4J_PASSWORD=...`。下文的 `export` 为 bash 写法。

### 2. 准备并导入图数据（纯 Neo4j）

数据链路：`yzw_shuju/cypher/computer_majors_refined.csv` → `yzw_shuju/csv/generate_csv.py` → `yzw_shuju/csv/nodes_*.csv / edges_*.csv` → `scripts/import_yzw_data.py` → Neo4j。

```bash
# 可选：从原始宽表重新生成拆分 CSV（仓库已包含生成结果，一般无需执行）
python yzw_shuju/csv/generate_csv.py

# 设置 Neo4j 连接信息后导入；--import-dir 填 Neo4j 的 import 目录（Neo4j Desktop 可在 DBMS → Open Folder → import 查看）
export NEO4J_URI=bolt://localhost:7687
export NEO4J_USER=neo4j
export NEO4J_PASSWORD=你的密码
python scripts/import_yzw_data.py --import-dir "C:/path/to/neo4j/import"

# 也可使用环境变量 NEO4J_IMPORT_DIR 代替 --import-dir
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

**演示脚本影响范围（会写入 Neo4j）**：
- `generate_score_data.py --with-demo-scores`：为最多 200 个 `AdmissionPlan` 随机写入伪造成分 `score2023/2024/2025`（280–420），不是真实数据，不能用于正式择校结论。
- `generate_favorites.py --with-demo-favorites`：用 `userId` 1–100 的 `:User` 影子节点随机创建 `FAVORITES` 关系；这些 `userId` 是假用户，可能和 MySQL 真实用户 ID 重合或对不上，只用于演示统计/收藏榜；正式环境不要执行。
- `scripts/create_admin.py`：同时写 MySQL `users`（`admin` / `admin123`）和 Neo4j `User{userId}` 影子节点；需要 MySQL `kaoyan_kg` 库和 `users` 表已存在（首次可先启动一次后端让 JPA 建表）。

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

访问 `http://localhost:5173`。API 基址通过 `VITE_API_BASE_URL` 配置，默认 `/api`；开发代理目标通过 `VITE_DEV_PROXY_TARGET` 配置，默认 `http://localhost:8080`（参考 `.env.example`）。

### 5. 生产部署（静态构建 + Nginx 反向代理）

```bash
cd Kaoyan_Frontend/kaoyan-web
VITE_API_BASE_URL=/api npm run build   # 产物在 dist/
```

将 `dist/` 放到 Nginx 静态目录，并配置 SPA 路由回退和 `/api` 反代：

```nginx
server {
    listen 80;
    server_name your.domain.com;
    root /var/www/kaoyan-web/dist;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;   # Vue Router history 模式回退
    }

    location /api/ {
        proxy_pass http://127.0.0.1:8080;   # 后端 Spring Boot
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    }
}
```

### 6. 初始化管理员（可选）

```bash
# 先设置 MYSQL_* / NEO4J_* 环境变量，并确认 MySQL kaoyan_kg 库及 users 表已存在
python scripts/create_admin.py
```

脚本会创建默认管理员 `admin`（初始密码 `admin123`），同时在 Neo4j 建 `:User` 影子节点；首次部署后请修改密码。

## 启动脚本说明

- `KaoyanKG_Backend/start-backend.bat`：Windows 下检查 Java/Maven、结束占用 8080 端口的进程并执行 `mvn spring-boot:run`；需要先配置好 `application-local.yml` 或环境变量。
- `Kaoyan_Frontend/start-frontend.bat`：进入 `kaoyan-web`，缺依赖时自动 `npm install`，然后 `npm run dev`。
- `yzw_shuju/start_mysql.bat`：仅用于 Windows 本地启动 MySQL，先设置 `MYSQL_HOME`（MySQL 安装目录）、可选 `MYSQL_INI`、`MYSQL_DATA`；例如：
  ```bat
  set MYSQL_HOME=D:\mysql
  set MYSQL_INI=D:\mysql\my.ini
  set MYSQL_DATA=D:\mysql\data
  yzw_shuju\start_mysql.bat
  ```
- `yzw_shuju/csv/generate_csv.py` 与 `scripts/import_yzw_data.py` 跨平台，不依赖 Windows 脚本。

## 常见错误排查

| 现象 | 原因与处理 |
|---|---|
| 启动报 `Unknown database 'kaoyan_kg'` | MySQL 未建库，先执行上面的 `CREATE DATABASE kaoyan_kg ...` |
| 启动报 `Neo4j schema initialization failed` / constraint exists | 旧库有重复节点（例如旧版整数 `AdmissionPlan.id` 与字符串 ID 混存、`uniDeptId` 与 `uni_dept_id` 混存）；清理旧图数据后重新导入，或按 `scripts/import_yzw_data.py --check-only` 的校验结果修复 |
| 导入报 `Couldn't load the external resource ... nodes_*.csv` | 没有通过 `scripts/import_yzw_data.py` 复制文件到 Neo4j import 目录；重新带正确 `--import-dir` 执行 |
| 导入报 `Neo4j import 目录不存在` / 权限错误 | 确认 `--import-dir` 指向 Neo4j 进程实际使用的 import 目录；Neo4j Desktop 可在 DBMS 设置中查看 |
| 导入报 `NEO4J_PASSWORD` 未设置或认证失败 | 导出环境变量，或使用 `application-local.yml` 中同一组 Neo4j 账号密码（注意导入脚本读取的是环境变量） |
| 后端启动报 MySQL / Neo4j 连接失败 | 检查服务是否启动、端口、`application-local.yml` 或环境变量是否正确；Neo4j 5 默认用户 `neo4j` 密码需已初始化 |
| 前端页面能开但接口 404 / Network Error | 开发模式检查 Vite 代理（`VITE_DEV_PROXY_TARGET`）与后端 8080；生产模式检查 Nginx `/api/` 反代和 `VITE_API_BASE_URL` |
| 升级后本地页面仍请求旧地址 | 检查浏览器缓存与 `dist` 是否重新构建；`src` 内已无硬编码 `localhost:8080` |
| 分数/趋势图为空 | 默认不导入也不伪造分数线，属正常空态；演示环境可显式执行 `--with-demo-scores` |
| 收藏榜为空或与“我的收藏”不一致 | 旧数据可能使用 `COLLECTED` 关系或挂在 `University` 上；当前统一为 `User-[:FAVORITES]->AdmissionPlan`，旧数据需迁移 |

## 给 AI / 贡献者的上下文

**核心不变量（改代码前必读）**
1. 学校/专业/招生计划/关系/分数只在 Neo4j；MySQL 只有 `users` 表。不要再把 `yzw_shuju/csv/` 导入 MySQL。
2. `AdmissionPlan.id` 是字符串业务 ID；`University` 用 `name` 作为业务唯一键，`code/level/type/rank` 可空；`Department` 唯一键是 `uni_dept_id`；`Major` 唯一键是 `code`。
3. 分数统一存 `AdmissionPlan.score2023/2024/2025`，不存在 `ScoreLine` 标签和 `HAS_SCORE` 关系（已删除）。
4. 收藏统一 `User-[:FAVORITES]->AdmissionPlan`，`planKey` 为 `学校:::院系:::专业:::方向`；评分是 `User-[:RATED]->University`。不要重新引入 `COLLECTED`、`FAVORITE` 单数或把收藏挂到 `University`。
5. 导入链路：`cypher/computer_majors_refined.csv`（原始）→ `csv/generate_csv.py` → `csv/nodes_*.csv`、`edges_*.csv`（**生成物，勿手改**）→ `csv/import_cypher.cql`（由 `scripts/import_yzw_data.py` 执行）。修改字段/关系时同步更新 `import_cypher.cql`、`Neo4jSchemaConfig`、实体与查询。
6. 后端唯一约束由 `Neo4jSchemaConfig` 启动时创建；`import_yzw_data.py` 也会创建同名约束。新增业务键时需要同时改两处。
7. 前端统一通过 `src/api/http.js` 发请求，禁止在页面里硬编码后端地址。

**改完后的验证命令**
```bash
# 后端编译
cd KaoyanKG_Backend && mvn -DskipTests clean compile

# 前端构建
cd Kaoyan_Frontend/kaoyan-web && npm run build

# Python 脚本语法检查
python -m py_compile scripts/import_yzw_data.py scripts/generate_score_data.py scripts/generate_favorites.py yzw_shuju/csv/generate_csv.py

# 图数据校验（需 Neo4j 可连接）
python scripts/import_yzw_data.py --check-only
```

**关键文件索引**
- 数据模型/约束：`KaoyanKG_Backend/src/main/java/com/example/kaoyankg/config/Neo4jSchemaConfig.java`、`entity/*.java`
- 图查询：`service/GraphService.java`、`StatsService.java`、`RecommendService.java`、`CompareService.java`
- 评分/收藏：`repository/RatingRepository.java`、`service/RecommendService.java`
- 导入：`scripts/import_yzw_data.py`、`yzw_shuju/csv/import_cypher.cql`、`yzw_shuju/csv/generate_csv.py`
- 前端请求与页面：`Kaoyan_Frontend/kaoyan-web/src/api/http.js`、`src/views/**`

## 数据说明

`yzw_shuju/cypher/computer_majors_refined.csv` 整理自中国研究生招生信息网公开信息，仅用于学习与研究；请遵守数据来源网站的使用条款，不要用于商业用途。

## 许可证

[MIT](./LICENSE)
