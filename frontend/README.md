# Snowfield Resort Frontend

Snowfield Resort 的 React + TypeScript + Vite 前端工程。

## 本地运行

```bash
npm install
npm run dev
```

开发服务器会将 `/api/**` 代理到 `http://localhost:8080`。业务 API 的 Axios 基础路径为 `/api/v1`。

## 质量检查

```bash
npm run lint
npm run test
npm run build
```

当前完成 INF-05 工程地基与 INF-06 路由/权限/通用状态层。Route 壳不含 Mock 数据；预订、订单和管理端真实业务联调仍由后续 UI 任务完成。
