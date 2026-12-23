# 考研知识图谱前端（kaoyan-web）

Vue 3 + Vite + Element Plus + ECharts 管理界面，开发端口 `5173`。完整项目说明见仓库根目录 [README.md](../../README.md)。

## API 配置

- `src/api/http.js`：统一 axios 实例，baseURL 读取 `VITE_API_BASE_URL`，默认 `/api`。
- `.env.example`：环境变量示例。
- 开发模式由 Vite 代理 `/api` 到 `VITE_DEV_PROXY_TARGET`（默认 `http://localhost:8080`）；生产环境请将 `/api` 反向代理到后端。

## 启动

```bash
npm install
npm run dev     # http://localhost:5173
npm run build   # 生产构建，输出到 dist/
```

## 目录

```
src/
├── api/http.js   # 统一请求客户端
├── components/   # 布局、对比栏等公共组件
├── router/       # 路由
├── stores/       # 前端状态
└── views/        # 页面（首页、检索、图谱、对比、推荐、个人中心、管理后台等）
```
