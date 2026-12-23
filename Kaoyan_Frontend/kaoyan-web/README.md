# 考研知识图谱前端（kaoyan-web）

Vue 3 + Vite + Element Plus + ECharts 管理界面，开发端口 `5173`，`/api` 代理到 `http://localhost:8080`。完整项目说明见仓库根目录 [README.md](../../README.md)。

## 启动

```bash
npm install
npm run dev     # 开发模式，http://localhost:5173
npm run build   # 生产构建，输出到 dist/
```

## 目录

```
src/
├── components/   # 布局、对比栏等公共组件
├── router/       # 路由
├── stores/       # 前端状态
└── views/        # 页面（首页、检索、图谱、对比、推荐、个人中心、管理后台等）
```
