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
npm run build
```

当前仅完成 INF-05 工程地基；预订、订单和管理端业务页面不在本次初始化范围内。
